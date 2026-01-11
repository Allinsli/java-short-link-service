package alina.commands;

import alina.config.AppConfig;
import alina.service.LinkService;
import alina.service.Printer;

public final class Dependencies {
    private Dependencies() {}

    public static LinkService service;
    public static Printer printer;
    public static AppConfig config;

    public static void init(LinkService s, Printer p, AppConfig c) {
        service = s;
        printer = p;
        config = c;
    }
}
