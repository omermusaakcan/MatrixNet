import java.util.ArrayList;
import java.util.LinkedList;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class NetworkAnalyzer {

    private int visitToken = 0;

    // Checks how many separate groups of hosts exist
    public int countComponents(HostMap network) {
        visitToken++;
        int groups = 0;
        ArrayList<Host> allHosts = network.getAllHosts();

        for (Host h : allHosts) {
            // Skip breached hosts as if they don't exist
            if (h.visitedToken != visitToken && !h.isCompromised) {
                groups++;
                bfsFloodFill(h);
            }
        }
        return groups;
    }

    private void bfsFloodFill(Host start) {
        LinkedList<Host> q = new LinkedList<>();
        start.visitedToken = visitToken;
        q.add(start);

        while (!q.isEmpty()) {
            Host u = q.poll();
            for (Backdoor tunnel : u.tunnels) {
                if (tunnel.isSealed) continue;

                Host v = tunnel.destination;
                if (v.isCompromised) continue;

                if (v.visitedToken != visitToken) {
                    v.visitedToken = visitToken;
                    q.add(v);
                }
            }
        }
    }

    public boolean checkForCycles(HostMap network) {
        visitToken++;
        ArrayList<Host> hosts = network.getAllHosts();

        for (Host h : hosts) {
            if (h.visitedToken != visitToken && !h.isCompromised) {
                if (dfsCycleCheck(h)) return true;
            }
        }
        return false;
    }

    // Standard DFS cycle detection
    private boolean dfsCycleCheck(Host start) {
        LinkedList<NodePair> stack = new LinkedList<>();
        stack.push(new NodePair(start, null));
        start.visitedToken = visitToken;

        while (!stack.isEmpty()) {
            NodePair curr = stack.pop();
            Host u = curr.node;
            Host parent = curr.parent;

            for (Backdoor tunnel : u.tunnels) {
                if (tunnel.isSealed) continue;
                Host v = tunnel.destination;
                if (v.isCompromised) continue;

                if (v.visitedToken != visitToken) {
                    v.visitedToken = visitToken;
                    stack.push(new NodePair(v, u));
                } else if (v != parent) {
                    // Found a back edge -> cycle
                    return true;
                }
            }
        }
        return false;
    }

    private static class NodePair {
        Host node;
        Host parent;
        NodePair(Host n, Host p) { node = n; parent = p; }
    }

    //  Command Handlers

    public void scanGrid(HostMap network, java.io.PrintStream out) {
        int cnt = countComponents(network);
        if (cnt <= 1) {
            out.print("Network is fully connected.\n");
        } else {
            out.print("Network has " + cnt + " disconnected components.\n");
        }
    }

    // "Host Breach" - check for Articulation Point
    public void checkArticulationPoint(HostMap network, String hostId, java.io.PrintStream out) {
        Host target = network.get(hostId);
        if (target == null) {
            out.print("Some error occurred in simulate_breach.\n");
            return;
        }

        int original = countComponents(network);

        // Remove host temporarily
        target.isCompromised = true;
        int broken = countComponents(network);
        target.isCompromised = false; // Restore

        if (broken > original) {
            out.print("Host " + hostId + " IS an articulation point.\n");
            out.print("Failure results in " + broken + " disconnected components.\n");
        } else {
            out.print("Host " + hostId + " is NOT an articulation point. Network remains the same.\n");
        }
    }

    // "Backdoor Breach" - check for Bridge
    public void checkBridge(HostMap network, String id1, String id2, java.io.PrintStream out) {
        Host h1 = network.get(id1);
        Host h2 = network.get(id2);
        Backdoor t1 = null;
        Backdoor t2 = null;

        if (h1 != null) {
            for (Backdoor b : h1.tunnels) {
                if (b.destination.id.equals(id2)) { t1 = b; break; }
            }
        }
        if (h2 != null) {
            for (Backdoor b : h2.tunnels) {
                if (b.destination.id.equals(id1)) { t2 = b; break; }
            }
        }

        if (h1 == null || h2 == null || t1 == null || t2 == null) {
            out.print("Some error occurred in simulate_breach.\n");
            return;
        }
        if (t1.isSealed) {
            // Can't breach what's already closed
            out.print("Some error occurred in simulate_breach.\n");
            return;
        }

        int original = countComponents(network);

        // Temporarily seal
        t1.isSealed = true;
        t2.isSealed = true;
        int broken = countComponents(network);
        t1.isSealed = false;
        t2.isSealed = false;

        if (broken > original) {
            out.print("Backdoor " + id1 + " <-> " + id2 + " IS a bridge.\n");
            out.print("Failure results in " + broken + " disconnected components.\n");
        } else {
            out.print("Backdoor " + id1 + " <-> " + id2 + " is NOT a bridge. Network remains the same.\n");
        }
    }

    public void generateReport(HostMap network, java.io.PrintStream out) {
        ArrayList<Host> list = network.getAllHosts();
        int hostCount = list.size();
        int activeTunnels = 0;
        long sumBw = 0;
        long sumClr = 0;

        for (Host h : list) {
            sumClr += h.clearanceLevel;
            for (Backdoor t : h.tunnels) {
                if (!t.isSealed) {
                    // Avoid double counting: only count if ID < destID
                    if (h.id.compareTo(t.destination.id) < 0) {
                        activeTunnels++;
                        sumBw += t.bandwidth;
                    }
                }
            }
        }

        int comps = countComponents(network);
        boolean hasCycle = checkForCycles(network);

        // Precision math for report
        BigDecimal avgBw = (activeTunnels == 0) ? BigDecimal.ZERO :
                BigDecimal.valueOf(sumBw).divide(BigDecimal.valueOf(activeTunnels), 1, RoundingMode.HALF_UP);

        BigDecimal avgClr = (hostCount == 0) ? BigDecimal.ZERO :
                BigDecimal.valueOf(sumClr).divide(BigDecimal.valueOf(hostCount), 1, RoundingMode.HALF_UP);

        out.print("--- Resistance Network Report ---\n");
        out.print("Total Hosts: " + hostCount + "\n");
        out.print("Total Unsealed Backdoors: " + activeTunnels + "\n");
        out.print("Network Connectivity: " + (comps <= 1 ? "Connected" : "Disconnected") + "\n");
        out.print("Connected Components: " + comps + "\n");
        out.print("Contains Cycles: " + (hasCycle ? "Yes" : "No") + "\n");
        out.print("Average Bandwidth: " + avgBw + "Mbps\n");
        out.print("Average Clearance Level: " + avgClr + "\n");
    }
}