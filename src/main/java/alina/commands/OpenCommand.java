package alina.commands;

import picocli.CommandLine;

@CommandLine.Command(name = "open", description = "Открыть ссылку по коду (в браузере)")
public class OpenCommand implements Runnable {

    @CommandLine.Parameters(index = "0", description = "Код короткой ссылки")
    private String code;

    @Override
    public void run() {
        Dependencies.service.open(code);
        Dependencies.printer.info("Opened in browser.");
    }
}
