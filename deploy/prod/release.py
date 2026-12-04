#!/usr/bin/python3
import fcntl
import hashlib
import os
import re
import shutil
import subprocess
import sys
import tarfile
import tempfile
import time
from pathlib import Path, PurePosixPath

PROD = Path("/opt/ayeezblog/deploy/prod")
HTML = Path("/var/lib/docker/volumes/html/_data")
BACKEND = "ayeezblog:latest"
MAX_BYTES = 160 * 1024 * 1024


def run(*args):
    return subprocess.check_output(args, text=True).strip()


def local_status(path):
    return run("curl", "-sS", "--max-time", "6", "--resolve", "blog.ayeez.cn:443:127.0.0.1",
               "-o", "/dev/null", "-w", "%{http_code}", "https://blog.ayeez.cn" + path)


def locked():
    if any(local_status(path) != "403" for path in ("/admin/", "/api/admin/post/list")):
        raise RuntimeError("Public administration must return 403")


def wait_for(check):
    for _ in range(45):
        try:
            if check():
                return
        except subprocess.CalledProcessError:
            pass
        time.sleep(2)
    raise RuntimeError("Health check failed")


def publish_backend(revision, digest, stage):
    previous = run("docker", "inspect", "-f", "{{.Image}}", "ayeezblog-backend")
    image = f"ayeezblog:{revision}"
    run("docker", "build", "--network", "none", "--pull=false",
        "--label", f"org.opencontainers.image.revision={revision}",
        "--label", f"cn.ayeez.jar.sha256={digest}",
        "-f", "/usr/local/share/ayeez-blog/Dockerfile.runtime", "-t", image, str(stage))

    def install(tag):
        run("docker", "tag", tag, BACKEND)
        run("docker", "compose", "--project-directory", str(PROD), "up",
            "-d", "--no-deps", "--no-build", "--pull", "never", "backend")
        wait_for(lambda: run("curl", "-fsS", "--max-time", "4", "-o", "/dev/null",
                             "http://127.0.0.1:8080/post/list") == "")
        run("docker", "exec", "nginx", "nginx", "-t")
        run("docker", "exec", "nginx", "nginx", "-s", "reload")
        wait_for(lambda: local_status("/api/post/list") == "200")
        locked()

    try:
        install(image)
    except (RuntimeError, subprocess.CalledProcessError):
        install(previous)
        raise


def replace_file(source, target):
    with tempfile.NamedTemporaryFile(dir=target.parent, delete=False) as out:
        tmp = Path(out.name)
        try:
            with source.open("rb") as src:
                shutil.copyfileobj(src, out)
            out.flush()
            tmp.chmod(0o644)
            os.replace(tmp, target)
        finally:
            tmp.unlink(missing_ok=True)


def publish_runtime(digest, stage):
    target = PROD / "runtime/runtime-config.yml"
    old = stage / "previous.yml"
    shutil.copyfile(target, old)
    replace_file(stage / "payload", target)

    def applied():
        headers = run("curl", "-fsS", "--max-time", "3", "-D", "-", "-o", "/dev/null",
                      "http://127.0.0.1:8080/post/runtime/config")
        return f"x-runtime-config-sha256: {digest}" in headers.lower().splitlines()

    try:
        wait_for(applied)
    except RuntimeError:
        replace_file(old, target)
        raise


def publish_site(kind, stage):
    source = stage / "site"
    source.mkdir()
    expanded = 0
    with tarfile.open(stage / "payload", "r|gz") as archive:
        for number, member in enumerate(archive, start=1):
            relative = PurePosixPath(member.name)
            expanded += member.size
            if (number > 8000 or expanded > MAX_BYTES or relative.is_absolute()
                    or ".." in relative.parts or (kind == "frontend" and relative.parts[:1] == ("admin",))):
                raise ValueError("Invalid site archive")
            target = source.joinpath(*relative.parts)
            if member.isdir():
                target.mkdir(parents=True, exist_ok=True)
            elif member.isfile() and relative.parts:
                target.parent.mkdir(parents=True, exist_ok=True)
                with archive.extractfile(member) as src, target.open("xb") as out:
                    shutil.copyfileobj(src, out)
            else:
                raise ValueError("Unsupported site archive entry")
    index = source / "index.html"
    if not index.is_file() or index.stat().st_size == 0:
        raise ValueError("Missing index.html")
    destination = HTML / "admin" if kind == "adminpanel" else HTML
    destination.mkdir(exist_ok=True)
    run("rsync", "-rt", "--exclude=/index.html", str(source) + "/", str(destination) + "/")
    old = stage / "previous.html"
    target = destination / "index.html"
    if target.exists():
        shutil.copyfile(target, old)
    try:
        replace_file(index, target)
        locked()
        if local_status("/") != "200":
            raise RuntimeError("Public blog failed after site deployment")
    except (RuntimeError, subprocess.CalledProcessError):
        if old.is_file():
            replace_file(old, target)
        else:
            target.unlink(missing_ok=True)
        raise


def main():
    command = sys.argv[1] if len(sys.argv) == 2 else ""
    if command == "health":
        locked()
        if local_status("/") != "200":
            raise RuntimeError("Public blog unavailable")
        print("Production release access verified")
        return
    match = re.fullmatch(r"(backend|frontend|adminpanel|runtime) ([a-f0-9]{40}) ([a-f0-9]{64})", command)
    if not match:
        raise ValueError("Unsupported release command")
    kind, revision, digest = match.groups()
    with tempfile.TemporaryDirectory(prefix="ayeez-release-") as temp:
        stage = Path(temp)
        target = stage / ("app.jar" if kind == "backend" else "payload")
        sha = hashlib.sha256()
        total = 0
        with target.open("xb") as out:
            for data in iter(lambda: sys.stdin.buffer.read(1024 * 1024), b""):
                total += len(data)
                if total > MAX_BYTES:
                    raise ValueError("Release payload too large")
                out.write(data)
                sha.update(data)
        if total == 0 or sha.hexdigest() != digest:
            raise ValueError("Release checksum mismatch")
        with open("/run/lock/ayeez-release.lock", "a") as lock:
            fcntl.flock(lock.fileno(), fcntl.LOCK_EX)
            locked()
            if kind == "backend":
                publish_backend(revision, digest, stage)
            elif kind == "runtime":
                publish_runtime(digest, stage)
            else:
                publish_site(kind, stage)
        print(f"Published {kind} {revision} sha256:{digest}")


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, RuntimeError, tarfile.TarError, subprocess.CalledProcessError) as error:
        sys.exit(str(error))
