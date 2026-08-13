# Automated Infrastructure & Network Monitoring Tool

Java · Networking Protocols (TCP/IP) · Operating System APIs

A Java desktop application that tracks real-time network latency /
reachability for a list of hosts, alongside local system resource
usage (CPU load, memory), using multithreading and asynchronous
socket polling to keep the UI responsive.

## Features

- **Async socket polling**: a single NIO `Selector` drives non-blocking
  TCP connect attempts to every monitored host concurrently, instead of
  spawning a thread per host (`LatencyPoller`).
- **Multithreading**: a dedicated scheduler thread pool drives polling
  on a fixed cadence off the Swing Event Dispatch Thread, marshaling
  results back via `SwingUtilities.invokeLater` (`MonitorScheduler`).
- **System resource tracking**: CPU load and memory usage sampled via
  `com.sun.management.OperatingSystemMXBean` (`SystemResourceSampler`).
- **Live Swing UI**: a status table (host, up/down, latency, last
  checked) plus a self-painted scrolling CPU chart — no external
  charting dependency.

## Project structure

```
network-monitor/
├── src/main/java/com/example/netmon/
│   ├── MonitorApp.java           # main window + entry point
│   ├── model/                    # HostMetric, SystemMetric
│   ├── monitor/
│   │   ├── LatencyPoller.java        # NIO selector-based async TCP polling
│   │   ├── SystemResourceSampler.java# CPU/memory sampling
│   │   └── MonitorScheduler.java     # multithreaded polling scheduler
│   └── ui/
│       ├── HostTableModel.java   # Swing table model
│       └── LiveLineChart.java    # lightweight scrolling chart component
└── pom.xml
```

## Run it locally

Requires JDK 17+ and Maven. This is a desktop Swing app, so it needs a
local display (won't run headless / inside a container without X11
forwarding).

```bash
cd network-monitor
mvn clean package
java -jar target/network-monitor.jar
```

A window opens showing:
- A live table of monitored hosts (`8.8.8.8:53`, `1.1.1.1:53`,
  `github.com:443`, `example.com:80` by default) with status, latency,
  and last-checked time, refreshed every 5 seconds.
- A live CPU-load chart and memory usage readout on the right.

### Customizing monitored hosts

Edit `DEFAULT_TARGETS` in `MonitorApp.java` (format: `"host:port"`),
then rebuild with `mvn clean package`.

## Run tests

This project doesn't currently include automated tests; `mvn clean package`
still compiles and packages the app. To add tests, drop JUnit 5 into
`pom.xml` and create classes under `src/test/java`.

## Push this project to GitHub

From inside the `network-monitor` folder:

```bash
git init
git add .
git commit -m "Initial commit: network & infrastructure monitoring tool"
git branch -M main
git remote add origin https://github.com/DEERAJ-S-S/network-monitor.git
git push -u origin main
```

Or with the GitHub CLI:

```bash
gh repo create network-monitor --public --source=. --remote=origin --push
```
"# network-monitor" 
