public class Backdoor {
    public Host destination;
    public int latency;
    public int bandwidth;
    public int firewall;
    public boolean isSealed;

    public Backdoor(Host destination, int latency, int bandwidth, int firewall) {
        this.destination = destination;
        this.latency = latency;
        this.bandwidth = bandwidth;
        this.firewall = firewall;
        this.isSealed = false; // Default state for new tunnels
    }
}