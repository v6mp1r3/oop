# Lab 2 – Formatters, Sinks, and a Local AI Agent (Track 2)

Plain Java, no external libraries (Java 11+).

```sh
javac -d out *.java

java -cp out LoggerDemo    # Part A: Formatter, ConsoleSink, both Logger constructors, Lab 1 validator, varargs bonus
java -cp out ToolboxDemo   # Toolbox tested alone, without the model
java -cp out Main          # the chat agent (start the LM Studio server first)
```

`Main` arguments (all optional, any order): `tier1|tier2|tier3`, `pirate|robot`, `TRACE|INFO|WARN|ERROR`, `model=<id>`, `url=<server>`
(default `http://localhost:1234`; Bionic serves on `http://localhost:1235`, so use `url=http://localhost:1235`).
Without `model=`, the first model listed by LM Studio is used. In the chat: `quit` exits, `/memory` prints the memory.

## Classes

| Class | Job |
|---|---|
| `Logger` | decides if a message is logged (static level); asks the formatter, gives the line to the sink |
| `Formatter` | builds the line from `%t %l %n %m %r`; fills `%` in messages with varargs (`%%` = literal `%`) |
| `ConsoleSink` | the only place in the logging code that prints |
| `ParenthesesValidator` | Lab 1 validator, now on the new logger |
| `Agent` | personality + memory + tools; the tool-call loop (max 3 tool calls per question) |
| `Memory` | conversation as whole exchanges; `tier1()` 4, `tier2()` 10, `tier3()` 30 messages |
| `Toolbox` | `get_time`, `get_date`, `calculator`, `roll_dice` |
| `LMStudioClient`, `LMStudioException` | HTTP to LM Studio (AI-assisted, as allowed by the handout) |
| `Message`, `LMResponse`, `Json` | data classes and a tiny JSON reader/writer |

## Composition / aggregation

- `new Logger(name)`: composition, because the logger creates its own `Formatter` and `ConsoleSink`.
- `new Logger(name, formatter, sink)`: aggregation, because one formatter and one sink are created in `main` and shared.
- `Agent` → `Memory`: aggregation, because it is created outside (`Memory.tier2()`) and passed in.
- `Agent` → `LMStudioClient`, `Toolbox`: composition, because the agent creates them itself.
