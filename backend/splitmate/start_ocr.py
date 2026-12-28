"""Start the pinned upstream FastAPI service on loopback without Docker."""
import getpass
import hashlib
import os
from pathlib import Path
import subprocess
import sys
import urllib.request

REV = "46cf4eb363fe7ad7cb86da661f1986b215c20779"
ROOT = Path(os.getenv("LOCALAPPDATA") or Path.home() / ".cache") / "SplitMate" / REV
FILES = {
    "server.py": "af330b216d286417ee0307ee3fab498f2058dfa49eccc631e50680508cfce203",
    "pyproject.toml": "1f888333a816435408c245176d364cf94d22c85c291acfe94d3cf9c4b71b87e0",
    "uv.lock": "9e32b598e9fd55246b288c1b24a241e54e383b195a1f718fd791d8b2c51f1fe8",
    "README.md": "67ee565c05dd2c65f312dbb5941a54905a2b4a9bd6bf411c249a5e5200e46842",
}


def main():
    if sys.version_info < (3, 11):
        sys.exit("Install Python 3.11 or newer.")
    ROOT.mkdir(parents=True, exist_ok=True)
    env = os.environ.copy()
    groq_key = env.pop("GROQ_API_KEY", "")
    custom_key = env.pop("OPENAI_API_KEY", "")
    env.pop("UV_PROJECT_ENVIRONMENT", None)
    for name, digest in FILES.items():
        path = ROOT / name
        if path.exists() and hashlib.sha256(path.read_bytes()).hexdigest() == digest:
            continue
        url = f"https://raw.githubusercontent.com/bhimrazy/receipt-ocr/{REV}/app/{name}"
        print("Downloading", name, flush=True)
        with urllib.request.urlopen(url, timeout=60) as response:
            data = response.read()
        if hashlib.sha256(data).hexdigest() != digest:
            sys.exit(f"Upstream integrity check failed for {name}")
        path.write_bytes(data)

    windows = os.name == "nt"
    bin_dir = "Scripts" if windows else "bin"
    python = "python.exe" if windows else "python"
    tool = ROOT / "tools" / bin_dir / python
    if not tool.exists():
        subprocess.run([sys.executable, "-m", "venv", "tools"], cwd=ROOT, env=env, check=True)
    if subprocess.run([tool, "-m", "uv", "--version"], cwd=ROOT, env=env,
                      stderr=subprocess.DEVNULL).returncode:
        subprocess.run([tool, "-m", "pip", "install", "uv==0.13.15"], cwd=ROOT, env=env, check=True)
    subprocess.run([tool, "-m", "uv", "sync", "--frozen", "--python", sys.executable],
                   cwd=ROOT, env=env, check=True)

    # receipt-ocr uses OpenAI-compatible variable names for all providers.
    provider = env.get("RECEIPT_PROVIDER", "groq").lower()
    if provider == "groq":
        env["OPENAI_BASE_URL"] = "https://api.groq.com/openai/v1"
        model = env.get("GROQ_MODEL") or "qwen/qwen3.8-27b"
        key = groq_key
    elif provider == "custom":
        if not env.get("OPENAI_BASE_URL") or not env.get("OPENAI_MODEL"):
            sys.exit("Set OPENAI_BASE_URL and OPENAI_MODEL for a custom provider.")
        model = env["OPENAI_MODEL"]
        key = custom_key
    else:
        sys.exit("RECEIPT_PROVIDER must be groq or custom.")
    print("Receipt images will be sent to", env["OPENAI_BASE_URL"], "using", model, flush=True)
    key = key or getpass.getpass(f"{provider} API key: ").strip()
    if not key or not model:
        sys.exit("Model and key required.")
    env.update(OPENAI_MODEL=model, OPENAI_API_KEY=key)
    server = ROOT / ".venv" / bin_dir / python
    return subprocess.call([server, "-m", "uvicorn", "server:app", "--host", "127.0.0.1",
                            "--port", "8000"], cwd=ROOT, env=env)


if __name__ == "__main__":
    try:
        sys.exit(main())
    except KeyboardInterrupt:
        pass
