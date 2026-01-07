import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintStream;
import java.util.Scanner;
import java.util.Locale;

public class Main {

    public static HostMap network = new HostMap();
    public static PathFinder pathFinder = new PathFinder();
    public static NetworkAnalyzer analyzer = new NetworkAnalyzer();

    public static void main(String[] args) throws FileNotFoundException {
        // Ensure decimal formatting matches the Oracle's requirement
        Locale.setDefault(Locale.US);

        if (args.length < 2) return;

        Scanner scanner = new Scanner(new File(args[0]));
        PrintStream out = new PrintStream(new File(args[1]));

        while (scanner.hasNextLine()) {

            String line = scanner.nextLine();
            if (line.isEmpty()) continue;

            String[] tokens = line.split("\\s+");
            String command = tokens[0];

            if (command.equals("spawn_host")) {
                String hostId = tokens[1];
                int clearance = Integer.parseInt(tokens[2]);

                // Check naming convention
                boolean invalidName = false;
                for (int i = 0; i < hostId.length(); i++) {
                    char c = hostId.charAt(i);
                    if (!((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || (c == '_'))) {
                        invalidName = true;
                    }
                }

                if (invalidName) {
                    out.print("Some error occurred in spawn_host.\n");
                } else if (network.get(hostId) != null) {
                    // ID must be unique
                    out.print("Some error occurred in spawn_host.\n");
                } else {
                    network.put(new Host(hostId, clearance));
                    out.print("Spawned host " + hostId + " with clearance level " + clearance + ".\n");
                }

            } else if (command.equals("link_backdoor")) {
                String id1 = tokens[1];
                String id2 = tokens[2];
                int lat = Integer.parseInt(tokens[3]);
                int bw = Integer.parseInt(tokens[4]);
                int fw = Integer.parseInt(tokens[5]);

                Host hostA = network.get(id1);
                Host hostB = network.get(id2);

                if (hostA == null || hostB == null || id1.equals(id2)) {
                    out.print("Some error occurred in link_backdoor.\n");
                    continue;
                }

                boolean tunnelExists = false;
                for (Backdoor tunnel : hostA.tunnels) {
                    if (tunnel.destination.id.equals(id2)) {
                        tunnelExists = true;
                        break;
                    }
                }

                if (tunnelExists) {
                    out.print("Some error occurred in link_backdoor.\n");
                } else {
                    // Backdoors are bidirectional
                    hostA.tunnels.add(new Backdoor(hostB, lat, bw, fw));
                    hostB.tunnels.add(new Backdoor(hostA, lat, bw, fw));

                    // New tunnels ruin the sorted order needed for trace_route
                    hostA.tunnelsSorted = false;
                    hostB.tunnelsSorted = false;

                    out.print("Linked " + id1 + " <-> " + id2 + " with latency " + lat + "ms, bandwidth " + bw + "Mbps, firewall " + fw + ".\n");
                }

            } else if (command.equals("seal_backdoor")) {
                String id1 = tokens[1];
                String id2 = tokens[2];

                Host hostA = network.get(id1);
                Host hostB = network.get(id2);

                if (hostA == null || hostB == null) {
                    out.print("Some error occurred in seal_backdoor.\n");
                    continue;
                }

                Backdoor tunnelA = null;
                Backdoor tunnelB = null;

                // Find the specific tunnel in both lists
                for (Backdoor t : hostA.tunnels) {
                    if (t.destination.id.equals(id2)) {
                        tunnelA = t;
                        break;
                    }
                }
                for (Backdoor t : hostB.tunnels) {
                    if (t.destination.id.equals(id1)) {
                        tunnelB = t;
                        break;
                    }
                }

                if (tunnelA == null || tunnelB == null) {
                    out.print("Some error occurred in seal_backdoor.\n");
                    continue;
                }

                // Toggle status
                if (tunnelA.isSealed) {
                    tunnelA.isSealed = false;
                    tunnelB.isSealed = false;
                    out.print("Backdoor " + id1 + " <-> " + id2 + " unsealed.\n");
                } else {
                    tunnelA.isSealed = true;
                    tunnelB.isSealed = true;
                    out.print("Backdoor " + id1 + " <-> " + id2 + " sealed.\n");
                }

            } else if (command.equals("trace_route")) {
                String srcId = tokens[1];
                String destId = tokens[2];
                int minBw = Integer.parseInt(tokens[3]);
                int lambda = Integer.parseInt(tokens[4]);

                Host source = network.get(srcId);
                Host target = network.get(destId);

                if (source == null || target == null) {
                    out.print("Some error occurred in trace_route.\n");
                    continue;
                }

                pathFinder.findOptimalPath(source, target, minBw, lambda, out);

            } else if (command.equals("scan_connectivity")) {
                analyzer.scanGrid(network, out);

            } else if (command.equals("simulate_breach")) {
                if (tokens.length == 2) {
                    analyzer.checkArticulationPoint(network, tokens[1], out);
                } else {
                    analyzer.checkBridge(network, tokens[1], tokens[2], out);
                }

            } else if (command.equals("oracle_report")) {
                analyzer.generateReport(network, out);
            }
        }

        scanner.close();
        out.close();
    }
}