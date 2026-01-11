package alina.commands;

import alina.service.LinkService;
import picocli.CommandLine;

import java.util.UUID;

@CommandLine.Command(name = "new", description = "Создать короткую ссылку")
public class NewCommand implements Runnable {

    @CommandLine.Parameters(index = "0", description = "Длинный URL (http/https)")
    private String url;

    @CommandLine.Option(names = "--uuid", description = "UUID пользователя (если уже есть)")
    private UUID uuid;

    @CommandLine.Option(names = "--limit", description = "Лимит переходов (0 = безлимит)")
    private Integer limit;

    @Override
    public void run() {
        LinkService.CreateResult r = Dependencies.service.create(url, uuid, limit);

        Dependencies.printer.info("OK");
        if (uuid == null) Dependencies.printer.info("UUID: " + r.ownerUuid());
        Dependencies.printer.info("Short: " + r.shortUrl());
        Dependencies.printer.info("Code: " + r.code());
        Dependencies.printer.info("Max clicks: " + r.maxClicks());
        Dependencies.printer.info("Expires at: " + r.expiresAt());
    }
}
