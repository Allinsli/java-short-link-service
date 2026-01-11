package alina.commands;

import alina.entity.Link;
import picocli.CommandLine;

import java.util.List;
import java.util.UUID;

@CommandLine.Command(name = "list", description = "Показать все ссылки пользователя")
public class ListCommand implements Runnable {

    @CommandLine.Option(names = "--uuid", required = true, description = "UUID пользователя")
    private UUID uuid;

    @Override
    public void run() {
        List<Link> links = Dependencies.service.list(uuid);
        if (links.isEmpty()) {
            Dependencies.printer.info("У тебя пока нет ссылок.");
            return;
        }
        Dependencies.printer.info("Твои ссылки:");
        for (Link l : links) {
            String max = (l.maxClicks == 0) ? "∞" : String.valueOf(l.maxClicks);
            Dependencies.printer.info("- " + l.code + " | " + l.originalUrl +
                    " | clicks " + l.clicksUsed + "/" + max +
                    " | expires " + l.expiresAt +
                    " | " + l.status);
        }
    }
}
