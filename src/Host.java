import java.util.ArrayList;

public class Host {
    public String id;
    public int clearanceLevel;
    public ArrayList<Backdoor> tunnels;

    // Store route calculation data here to avoid Map lookups
    public ArrayList<PathFinder.RouteNode> routeCache;
    public int searchId; // "Cookie" to check if visited in current search

    // Analysis flags
    public int visitedToken;
    public boolean isCompromised; // For simulate_breach

    public boolean tunnelsSorted;

    public Host(String id, int clearanceLevel) {
        this.id = id;
        this.clearanceLevel = clearanceLevel;
        this.tunnels = new ArrayList<>();
        this.routeCache = new ArrayList<>();
        this.searchId = -1;
        this.visitedToken = -1;
        this.isCompromised = false;
        this.tunnelsSorted = true;
    }

    // Sort neighbors by ID so pathfinding picks lexicographically smallest route naturally
    public void sortTunnels() {
        if (!tunnelsSorted) {
            quickSort(tunnels, 0, tunnels.size() - 1);
            tunnelsSorted = true;
        }
    }

    private void quickSort(ArrayList<Backdoor> list, int low, int high) {
        if (low < high) {
            int pi = partition(list, low, high);
            quickSort(list, low, pi - 1);
            quickSort(list, pi + 1, high);
        }
    }

    private int partition(ArrayList<Backdoor> list, int low, int high) {
        Backdoor pivot = list.get(high);
        int i = (low - 1);

        for (int j = low; j < high; j++) {
            // Lexicographical comparison of Host IDs
            if (list.get(j).destination.id.compareTo(pivot.destination.id) < 0) {
                i++;
                swap(list, i, j);
            }
        }
        swap(list, i + 1, high);
        return i + 1;
    }

    private void swap(ArrayList<Backdoor> list, int i, int j) {
        Backdoor temp = list.get(i);
        list.set(i, list.get(j));
        list.set(j, temp);
    }

    @Override
    public String toString() {
        return id;
    }
}