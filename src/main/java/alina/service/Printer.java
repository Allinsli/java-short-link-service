package alina.service;

public class Printer {
    public void info(String msg) {
        System.out.println(msg);
    }

    public void error(String msg) {
        System.out.println("ERROR: " + msg);
    }

    public void notifyUser(String msg) {
        System.out.println("NOTIFY: " + msg);
    }
}
