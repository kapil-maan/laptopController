# LaptopController — Python Server

Control your laptop from your Android phone over local WiFi.

## Setup

### 1. Install Python dependencies
```bash
pip install -r requirements.txt
```

**Windows extras** (optional, for better performance):
```bash
pip install dxcam          # Fastest screen capture (DirectX)
pip install pycaw comtypes # Exact volume level control
pip install keyboard        # Must run as Administrator
```

### 2. Start the server
```bash
python start_server.py
```
The server will print your IP, port, and token. Enter these in the Android app.

**Or set a fixed token via environment variable:**
```bash
# Windows
set LAPTOP_CTRL_TOKEN=my-secret-token
python start_server.py

# Mac/Linux
LAPTOP_CTRL_TOKEN=my-secret-token python start_server.py
```

### 3. Configure the Android app
- Open the app → enter your laptop's IP address, port (`8765`), and token
- Both devices must be on the **same WiFi network**

## Features
- 🖱️ Trackpad with 1-finger move, 2-finger scroll, tap/double-tap/long-press
- ⌨️ Keyboard with text input and 29+ shortcuts/macros
- 🎵 Media controls (play/pause, next/prev, volume)
- 📺 Live screen stream (MJPEG)
- 💻 System stats (CPU, RAM, battery, disk)
- ⚡ Power controls (shutdown, restart, sleep, lock)
- 📁 File browser (browse, download, preview, rename, delete)
- 🖥️ Terminal (run shell commands remotely)

## API Documentation
Once running, visit: `http://<your-ip>:8765/docs`

## Firewall Note
Allow port `8765` through your firewall:
- **Windows**: Windows Defender Firewall → Allow an app → Python
- **Linux**: `sudo ufw allow 8765`
- **Mac**: System Preferences → Security → Firewall → allow incoming
