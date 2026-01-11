package alina.commands;

import alina.config.AppConfig;
import alina.service.LinkService;
import alina.service.Printer;
import picocli.CommandLine;

@CommandLine.Command(
        name = "shortener",
        description = "CLI сервис сокращения ссылок (автор: Алина)",
        mixinStandardHelpOptions = true,
        subcommands = {
                NewCommand.class,
                OpenCommand.class,
                ListCommand.class,
                EditCommand.class,
                DeleteCommand.class
        }
)
public class RootCommand implements Runnable {

    public RootCommand(LinkService service, Printer printer, AppConfig config) {
        Dependencies.init(service, printer, config);
    }

    @Override
    public void run() {
        new CommandLine(this).usage(System.out);
    }
}
