package alina;

import alina.commands.RootCommand;
import alina.config.AppConfig;
import alina.repository.LinkRepository;
import alina.repository.impl.FileLinkRepository;
import alina.service.CleanupScheduler;
import alina.service.LinkService;
import alina.service.Printer;
import picocli.CommandLine;

public class Main {
    public static void main(String[] args) {
        AppConfig config = AppConfig.load();

        Printer printer = new Printer();
        LinkRepository repo = new FileLinkRepository(config.storageFile());
        LinkService service = new LinkService(repo, config, printer);

        CleanupScheduler scheduler = new CleanupScheduler(service, config.cleanupInterval());
        scheduler.start();
        Runtime.getRuntime().addShutdownHook(new Thread(scheduler::stop));

        int exitCode = new CommandLine(new RootCommand(service, printer, config)).execute(args);
        System.exit(exitCode);
    }
}
