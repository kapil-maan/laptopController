# config.py
import secrets
import os

# ── Auth Token ─────────────────────────────────────────────────────────────
# Set via environment variable for deployment, or change the default below.
# IMPORTANT: Change this before running — do NOT leave the placeholder!
# Example:  export LAPTOP_CTRL_TOKEN="my-long-random-secret"
AUTH_TOKEN = os.environ.get("LAPTOP_CTRL_TOKEN", "kapil")

SECRET_KEY = secrets.token_hex(32)
PORT = int(os.environ.get("LAPTOP_CTRL_PORT", "8765"))
HOST = "0.0.0.0"  # Listen on all interfaces

# Screen capture settings
SCREEN_FPS = 15
SCREEN_QUALITY = 60  # JPEG quality 1-100
