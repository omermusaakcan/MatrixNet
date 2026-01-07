# MatrixNet: The Operator's Console

## 📖 Overview
MatrixNet is a graph theory-based simulation designed to manage and analyze a covert network infrastructure. The system models "Hosts" as nodes and "Backdoors" as edges, requiring advanced pathfinding and topology analysis algorithms to maintain network integrity against "Agents".

This project focuses on **Multi-Objective Optimization** and **Graph Connectivity** analysis.

## 🚀 Key Features
* **Multi-Objective Shortest Path:** Implements a specialized routing algorithm (Dijkstra variant) to trace covert routes. The pathfinding logic respects three simultaneous constraints:
    * **Bandwidth:** Minimum required throughput.
    * **Security:** Clearance levels vs. Firewall ratings.
    * **Dynamic Latency:** Accounts for congestion factors ($\lambda$).
* **Network Topology Analysis:** Features a "Breach Simulation" tool that identifies **Articulation Points** (critical hosts) and **Bridges** (critical links) whose removal would disconnect the network.
* **Cycle Detection & Connectivity:** Efficiently scans the graph to detect cycles and count connected components.

## 🛠️ Technical Details
* **Language:** Java
* **Algorithms:** Dijkstra's Algorithm (Modified), BFS/DFS for connectivity, Articulation Point finding.
* **Performance:** Optimized to process ~500,000 commands on large graphs within seconds.
* **Data Structures:** Adjacency Lists, Custom Priority Queues.

## 💻 How to Run

```bash
# Compile
javac src/*.java

# Run
# Usage: java Main <input_file> <output_file>
java src.Main input.txt output.txt