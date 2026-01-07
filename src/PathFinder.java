import java.util.ArrayList;

public class PathFinder {

    public static class RouteNode implements Comparable<RouteNode> {
        Host host;
        int totalLatency;
        int hops;
        RouteNode parent;
        long arrivalTime; // Used for stable sorting (FIFO)

        public RouteNode(Host host, int totalLatency, int hops, RouteNode parent, long arrivalTime) {
            this.host = host;
            this.totalLatency = totalLatency;
            this.hops = hops;
            this.parent = parent;
            this.arrivalTime = arrivalTime;
        }

        @Override
        public int compareTo(RouteNode other) {

            //  Smallest dynamic latency
            if (this.totalLatency != other.totalLatency) {
                return Integer.compare(this.totalLatency, other.totalLatency);
            }
            // Fewer segments
            if (this.hops != other.hops) {
                return Integer.compare(this.hops, other.hops);
            }
            // Since neighbors are pushed in sorted order, arrivalTime preserves that order.
            return Long.compare(this.arrivalTime, other.arrivalTime);
        }
    }

    // Manual MinHeap since PriorityQueue is not allowed
    static class MinHeap {
        private RouteNode[] heap;
        private int size;

        public MinHeap(int capacity) {
            heap = new RouteNode[capacity];
            size = 0;
        }

        public void add(RouteNode node) {
            if (size >= heap.length) {
                // Resize if we hit the limit (unlikely with 1000 but safe)
                RouteNode[] temp = new RouteNode[heap.length * 2];
                System.arraycopy(heap, 0, temp, 0, heap.length);
                heap = temp;
            }
            heap[size] = node;
            heapifyUp(size);
            size++;
        }

        public RouteNode poll() {
            if (size == 0) return null;
            RouteNode root = heap[0];
            heap[0] = heap[size - 1];
            size--;
            heapifyDown(0);
            return root;
        }

        public boolean isEmpty() {
            return size == 0;
        }

        private void heapifyUp(int idx) {
            while (idx > 0) {
                int p = (idx - 1) / 2;
                if (heap[idx].compareTo(heap[p]) < 0) {
                    swap(idx, p);
                    idx = p;
                } else {
                    break;
                }
            }
        }

        private void heapifyDown(int idx) {
            int min = idx;
            int l = 2 * idx + 1;
            int r = 2 * idx + 2;

            if (l < size && heap[l].compareTo(heap[min]) < 0) min = l;
            if (r < size && heap[r].compareTo(heap[min]) < 0) min = r;

            if (idx != min) {
                swap(idx, min);
                heapifyDown(min);
            }
        }

        private void swap(int i, int j) {
            RouteNode t = heap[i];
            heap[i] = heap[j];
            heap[j] = t;
        }
    }

    // Global counter to avoid resetting every host's visited flag (cookie pattern)
    private static int pathSearchId = 0;

    public void findOptimalPath(Host start, Host end, int minBw, int lambda, java.io.PrintStream out) {
        if (start == end) {
            out.print("Optimal route " + start.id + " -> " + end.id + ": " + start.id + " (Latency = 0ms)\n");
            return;
        }

        pathSearchId++;
        MinHeap pq = new MinHeap(2000);
        long counter = 0; // Ensures stable sort

        pq.add(new RouteNode(start, 0, 0, null, counter++));
        RouteNode destNode = null;

        while (!pq.isEmpty()) {
            RouteNode curr = pq.poll();

            if (curr.host == end) {
                destNode = curr;
                break;
            }

            if (isSuboptimal(curr, pathSearchId)) continue;
            recordVisit(curr, pathSearchId);

            //Sort tunnels to satisfy Rule 3 (Lexicographical)
            curr.host.sortTunnels();

            for (Backdoor tunnel : curr.host.tunnels) {
                if (tunnel.isSealed) continue;
                if (tunnel.bandwidth < minBw) continue;
                // Check clearance: Source host must satisfy firewall of the tunnel
                if (curr.host.clearanceLevel < tunnel.firewall) continue;

                Host nextHost = tunnel.destination;

                // Dynamic latency: base + lambda * (step_index)
                int stepCost = tunnel.latency + (lambda * curr.hops);
                int totalCost = curr.totalLatency + stepCost;

                pq.add(new RouteNode(nextHost, totalCost, curr.hops + 1, curr, counter++));
            }
        }

        if (destNode != null) {
            // Reconstruct path
            StringBuilder sb = new StringBuilder();
            ArrayList<String> path = new ArrayList<>();
            RouteNode ptr = destNode;
            while (ptr != null) {
                path.add(ptr.host.id);
                ptr = ptr.parent;
            }

            // Path is backwards, flip it
            for (int i = 0; i < path.size() / 2; i++) {
                String tmp = path.get(i);
                path.set(i, path.get(path.size() - 1 - i));
                path.set(path.size() - 1 - i, tmp);
            }

            for (int i = 0; i < path.size(); i++) {
                sb.append(path.get(i));
                if (i < path.size() - 1) sb.append(" -> ");
            }

            out.print("Optimal route " + start.id + " -> " + end.id + ": " + sb.toString() +
                    " (Latency = " + destNode.totalLatency + "ms)\n");
        } else {
            out.print("No route found from " + start.id + " to " + end.id + "\n");
        }
    }

    private boolean isSuboptimal(RouteNode node, int searchToken) {
        if (node.host.searchId != searchToken) {
            node.host.searchId = searchToken;
            node.host.routeCache.clear();
            return false;
        }
        // If we found a path to this node that is better in both metrics, skip this one
        for (RouteNode prev : node.host.routeCache) {
            if (prev.hops <= node.hops && prev.totalLatency <= node.totalLatency) {
                return true;
            }
        }
        return false;
    }

    private void recordVisit(RouteNode node, int searchToken) {
        // remove old cache entries that are strictly worse than current
        ArrayList<RouteNode> badEntries = new ArrayList<>();
        for (RouteNode prev : node.host.routeCache) {
            if (node.hops <= prev.hops && node.totalLatency <= prev.totalLatency) {
                badEntries.add(prev);
            }
        }
        node.host.routeCache.removeAll(badEntries);
        node.host.routeCache.add(node);
    }
}