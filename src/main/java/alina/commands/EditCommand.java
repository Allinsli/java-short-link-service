package alina.commands;

import picocli.CommandLine;

import java.util.UUID;

@CommandLine.Command(name = "edit", description = "Изменить лимит переходов (только владелец)")
public class EditCommand implements Runnable {

    @CommandLine.Option(names = "--uuid", required = true, description = "UUID владельца")
    private UUID uuid;

    @CommandLine.Parameters(index = "0", description = "Код короткой ссылки")
    private String code;

    @CommandLine.Option(names = "--limit", required = true, description = "Новый лимит (0 = безлимит)")
    private int limit;

    @Override
    public void run() {
        Dependencies.service.editLimit(uuid, code, limit);
        Dependencies.printer.info("OK");
    }
}
