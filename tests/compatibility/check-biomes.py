"""Run locate-biome probes against an isolated, preconfigured Minecraft server."""

import argparse
import re
import subprocess
import time
from pathlib import Path


def wait_for(process, log, pattern, timeout, offset=0):
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        with log.open("rb") as stream:
            stream.seek(offset)
            output = stream.read().decode("utf-8", errors="replace")
        if match := re.search(pattern, output, re.MULTILINE):
            return match
        if process.poll() is not None:
            break
        time.sleep(0.25)
    raise RuntimeError(f"Missing server output {pattern!r}. See {log}")


def send(process, command):
    process.stdin.write(command + "\n")
    process.stdin.flush()


def probe(process, log, specification, should_find, x, y, z, load_chunks):
    dimension, biome = specification.split("=", 1)
    if not all(re.fullmatch(r"[a-z0-9_.-]+:[a-z0-9_/.-]+", key) for key in (dimension, biome)):
        raise ValueError(f"Expected dimension=biome with namespaced IDs: {specification}")
    offset = log.stat().st_size
    send(process, f"execute in {dimension} positioned {x} {y} {z} run locate biome {biome}")
    biome_pattern = re.escape(biome)
    result = wait_for(process, log, rf"(?P<found>The nearest {biome_pattern} is at [^\r\n]+)|"
                       rf'Could not find a biome of type "{biome_pattern}" within reasonable distance',
                       60, offset)
    if bool(result["found"]) != should_find:
        raise AssertionError(f"{specification}: {result[0]}")
    print(f"{specification}: {result[0]}", flush=True)
    if should_find and load_chunks:
        coords = re.search(r"\[(-?\d+), (-?\d+), (-?\d+)\]", result["found"])
        if not coords:
            raise AssertionError(f"Unable to read located coordinates: {result[0]}")
        px, _, pz = map(int, coords.groups())
        offset = log.stat().st_size
        send(process, f"execute in {dimension} run forceload add {px - 16} {pz - 16} {px + 16} {pz + 16}")
        wait_for(process, log, r"Marked (?:chunk|\d+ chunks)", 30, offset)
        marker = "COMPAT_CHUNK_LOADED"
        for _ in range(60):
            offset = log.stat().st_size
            send(process, f"execute in {dimension} if loaded {px} 64 {pz} run say {marker}")
            try:
                wait_for(process, log, r"\[Server\] " + marker, 1, offset)
                break
            except RuntimeError:
                if process.poll() is not None:
                    raise
        else:
            raise AssertionError(f"Unable to load the located chunk for {biome}")
        send(process, f"execute in {dimension} run forceload remove {px - 16} {pz - 16} {px + 16} {pz + 16}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--server-dir", type=Path, required=True)
    parser.add_argument("--find", action="append", default=[], metavar="DIMENSION=BIOME")
    parser.add_argument("--missing", action="append", default=[], metavar="DIMENSION=BIOME")
    parser.add_argument("--origin", nargs=3, type=int, default=(2400, 70, 0), metavar=("X", "Y", "Z"))
    parser.add_argument("--load-chunks", action="store_true")
    parser.add_argument("--startup-timeout", type=int, default=300)
    parser.add_argument("command", nargs=argparse.REMAINDER)
    args = parser.parse_args()
    command = args.command[1:] if args.command[:1] == ["--"] else args.command
    if not command or not (args.find or args.missing):
        parser.error("Provide a server command and at least one biome probe")
    server = args.server_dir.resolve(strict=True)
    log = server / f"biome-compat-{time.time_ns()}.log"
    with log.open("wb") as stream, subprocess.Popen(
            command, cwd=server, stdin=subprocess.PIPE, stdout=stream, stderr=subprocess.STDOUT,
            text=True, encoding="utf-8") as process:
        try:
            wait_for(process, log, r'Done \([\d.,]+s\)!', args.startup_timeout)
            for key in args.find:
                probe(process, log, key, True, *args.origin, args.load_chunks)
            for key in args.missing:
                probe(process, log, key, False, *args.origin, False)
        finally:
            if process.poll() is None:
                try:
                    send(process, "stop")
                    process.wait(timeout=45)
                except (OSError, subprocess.TimeoutExpired):
                    process.kill()
                    process.wait()


if __name__ == "__main__":
    main()
