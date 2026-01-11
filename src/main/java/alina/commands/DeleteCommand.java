package alina.commands;

import picocli.CommandLine;

import java.util.UUID;

@CommandLine.Command(name = "delete", description = "Удалить ссылку (только владелец)")
public class DeleteCommand implements Runnable {

    @CommandLine.Option(names = "--uuid", required = true, description = "UUID владельца")
    private UUID uuid;

    @CommandLine.Parameters(index = "0", description = "Код короткой ссылки")
    private String code;

    @Override
    public void run() {
        Dependencies.service.delete(uuid, code);
        Dependencies.printer.info("OK");
    }
}
