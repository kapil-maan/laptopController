# utils/system_info.py
import platform
import socket
import time
import os
import psutil
from datetime import datetime, timedelta


def get_os_name() -> str:
    return platform.system()  # "Windows", "Darwin", "Linux"


def get_full_system_info() -> dict:
    """
    Returns a complete snapshot of system information.
    Called by /system/info endpoint.
    """
    cpu        = _get_cpu_info()
    memory     = _get_memory_info()
    disk       = _get_disk_info()
    battery    = _get_battery_info()
    network    = _get_network_info()
    os_info    = _get_os_info()
    uptime     = _get_uptime()

    return {
        "cpu":     cpu,
        "memory":  memory,
        "disk":    disk,
        "battery": battery,
        "network": network,
        "os":      os_info,
        "uptime":  uptime
    }


def get_quick_stats() -> dict:
    """
    Lightweight stats for frequent polling (every 3 seconds).
    Only collects what the dashboard needs — fast.
    """
    battery = psutil.sensors_battery()

    return {
        "cpu_percent":      psutil.cpu_percent(interval=0.1),
        "ram_percent":      psutil.virtual_memory().percent,
        "ram_used_gb":      round(psutil.virtual_memory().used / (1024 ** 3), 1),
        "ram_total_gb":     round(psutil.virtual_memory().total / (1024 ** 3), 1),
        "disk_percent":     psutil.disk_usage("/").percent,
        "battery_percent":  round(battery.percent, 1) if battery else None,
        "battery_plugged":  battery.power_plugged if battery else None,
        "battery_secs_left": battery.secsleft if battery else None,
        "platform":         platform.system(),
        "timestamp":        datetime.now().isoformat()
    }


# ── Private helpers ────────────────────────────────────────────────────

def _get_cpu_info() -> dict:
    freq = psutil.cpu_freq()
    temps = {}

    # CPU temperature (Linux/Mac only — Windows needs 3rd party)
    try:
        sensor_data = psutil.sensors_temperatures()
        if sensor_data:
            for name, entries in sensor_data.items():
                if entries:
                    temps[name] = round(entries[0].current, 1)
    except (AttributeError, Exception):
        pass  # Windows doesn't support sensors_temperatures natively

    return {
        "percent":          psutil.cpu_percent(interval=0.1),
        "per_core_percent": psutil.cpu_percent(interval=0.1, percpu=True),
        "core_count":       psutil.cpu_count(logical=False),
        "thread_count":     psutil.cpu_count(logical=True),
        "freq_current_mhz": round(freq.current, 0) if freq else None,
        "freq_max_mhz":     round(freq.max, 0) if freq else None,
        "brand":            _get_cpu_brand(),
        "temperatures":     temps
    }


def _get_cpu_brand() -> str:
    try:
        if platform.system() == "Windows":
            import subprocess
            result = subprocess.run(
                ["wmic", "cpu", "get", "name"],
                capture_output=True, text=True, timeout=3
            )
            lines = [l.strip() for l in result.stdout.splitlines() if l.strip()]
            return lines[1] if len(lines) > 1 else "Unknown"

        elif platform.system() == "Darwin":
            import subprocess
            result = subprocess.run(
                ["sysctl", "-n", "machdep.cpu.brand_string"],
                capture_output=True, text=True, timeout=3
            )
            return result.stdout.strip()

        else:  # Linux
            with open("/proc/cpuinfo") as f:
                for line in f:
                    if "model name" in line:
                        return line.split(":")[1].strip()
    except Exception:
        pass
    return platform.processor() or "Unknown CPU"


def _get_memory_info() -> dict:
    vm = psutil.virtual_memory()
    sm = psutil.swap_memory()

    return {
        "total_bytes":    vm.total,
        "available_bytes":vm.available,
        "used_bytes":     vm.used,
        "percent":        vm.percent,
        "total_gb":       round(vm.total / (1024 ** 3), 2),
        "used_gb":        round(vm.used / (1024 ** 3), 2),
        "available_gb":   round(vm.available / (1024 ** 3), 2),
        "swap_total_gb":  round(sm.total / (1024 ** 3), 2),
        "swap_used_gb":   round(sm.used / (1024 ** 3), 2),
        "swap_percent":   sm.percent
    }


def _get_disk_info() -> list:
    disks = []
    for partition in psutil.disk_partitions(all=False):
        # Skip optical drives, snap mounts, etc.
        if "cdrom" in partition.opts or partition.fstype == "":
            continue
        try:
            usage = psutil.disk_usage(partition.mountpoint)
            disks.append({
                "device":      partition.device,
                "mountpoint":  partition.mountpoint,
                "fstype":      partition.fstype,
                "total_gb":    round(usage.total / (1024 ** 3), 2),
                "used_gb":     round(usage.used / (1024 ** 3), 2),
                "free_gb":     round(usage.free / (1024 ** 3), 2),
                "percent":     usage.percent
            })
        except PermissionError:
            pass

    return disks


def _get_battery_info() -> dict | None:
    battery = psutil.sensors_battery()
    if battery is None:
        return None

    secs_left = battery.secsleft
    time_left = None
    if secs_left > 0 and secs_left != psutil.POWER_TIME_UNLIMITED:
        td = timedelta(seconds=secs_left)
        hours, rem = divmod(td.seconds, 3600)
        minutes, _ = divmod(rem, 60)
        time_left = f"{hours}h {minutes}m"

    return {
        "percent":     round(battery.percent, 1),
        "plugged":     battery.power_plugged,
        "time_left":   time_left,
        "secs_left":   secs_left if secs_left > 0 else None,
        "status":      "Charging" if battery.power_plugged else "Discharging"
    }


def _get_network_info() -> dict:
    try:
        hostname  = socket.gethostname()
        local_ip  = socket.gethostbyname(hostname)
    except Exception:
        hostname = "unknown"
        local_ip = "unknown"

    interfaces = {}
    for iface, addrs in psutil.net_if_addrs().items():
        for addr in addrs:
            if addr.family == socket.AF_INET:  # IPv4 only
                interfaces[iface] = addr.address

    # Network I/O stats
    net_io = psutil.net_io_counters()

    return {
        "hostname":         hostname,
        "local_ip":         local_ip,
        "interfaces":       interfaces,
        "bytes_sent_mb":    round(net_io.bytes_sent / (1024 ** 2), 2),
        "bytes_recv_mb":    round(net_io.bytes_recv / (1024 ** 2), 2),
        "packets_sent":     net_io.packets_sent,
        "packets_recv":     net_io.packets_recv
    }


def _get_os_info() -> dict:
    return {
        "system":       platform.system(),
        "release":      platform.release(),
        "version":      platform.version(),
        "machine":      platform.machine(),
        "processor":    platform.processor(),
        "hostname":     platform.node(),
        "python":       platform.python_version(),
        "boot_time":    datetime.fromtimestamp(
                            psutil.boot_time()
                        ).strftime("%Y-%m-%d %H:%M:%S")
    }


def _get_uptime() -> dict:
    boot_time   = psutil.boot_time()
    uptime_secs = time.time() - boot_time
    td          = timedelta(seconds=int(uptime_secs))
    days        = td.days
    hours, rem  = divmod(td.seconds, 3600)
    minutes, _  = divmod(rem, 60)

    return {
        "seconds":      int(uptime_secs),
        "days":         days,
        "hours":        hours,
        "minutes":      minutes,
        "readable":     f"{days}d {hours}h {minutes}m"
    }


def get_top_processes(limit: int = 20) -> list:
    """
    Returns top processes sorted by CPU usage.
    Used by /system/processes endpoint.
    """
    processes = []

    for proc in psutil.process_iter([
        "pid", "name", "status",
        "cpu_percent", "memory_percent",
        "memory_info", "create_time", "username"
    ]):
        try:
            info = proc.info

            # Skip zombie / dead processes
            if info["status"] in (
                psutil.STATUS_ZOMBIE, psutil.STATUS_DEAD
            ):
                continue

            # Safely get memory in MB
            mem_mb = 0
            if info.get("memory_info"):
                mem_mb = round(info["memory_info"].rss / (1024 ** 2), 1)

            processes.append({
                "pid":            info["pid"],
                "name":           info["name"] or "Unknown",
                "status":         info["status"],
                "cpu_percent":    round(info["cpu_percent"] or 0, 1),
                "memory_percent": round(info["memory_percent"] or 0, 1),
                "memory_mb":      mem_mb,
                "username":       info.get("username", ""),
                "created":        datetime.fromtimestamp(
                                      info["create_time"]
                                  ).strftime("%H:%M:%S")
                                  if info.get("create_time") else ""
            })
        except (psutil.NoSuchProcess, psutil.AccessDenied, psutil.ZombieProcess):
            continue

    # Sort by CPU first, memory second
    processes.sort(
        key=lambda x: (x["cpu_percent"], x["memory_percent"]),
        reverse=True
    )
    return processes[:limit]


def kill_process(pid: int) -> dict:
    """
    Attempt to terminate then kill a process by PID.
    Returns result dict.
    """
    try:
        proc = psutil.Process(pid)
        name = proc.name()
        proc.terminate()

        # Wait up to 3 seconds for graceful termination
        try:
            proc.wait(timeout=3)
        except psutil.TimeoutExpired:
            proc.kill()  # Force kill if graceful failed

        return {"success": True, "pid": pid, "name": name}

    except psutil.NoSuchProcess:
        return {"success": False, "error": f"Process {pid} not found"}

    except psutil.AccessDenied:
        return {"success": False, "error": f"Access denied to kill {pid}"}

    except Exception as e:
        return {"success": False, "error": str(e)}