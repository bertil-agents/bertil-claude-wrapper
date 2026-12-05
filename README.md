# Bertil Claude Wrapper

A small Java 17 library that runs the [Claude Code](https://claude.com/claude-code) CLI (`claude --print`) from Java code. You send a prompt, it blocks until Claude Code has answered, and you get the answer back as an object. Every prompt on the same instance continues the same conversation.

> **Status:** a working proof of concept, still in development. The API may change.

## Usage

```java
// Your own logger: you decide what happens with everything the wrapper logs
LogServiceInterface logService = new LogServiceInterface() {

    public void log(Class<?> c, String message) {
        System.out.println("[" + c.getSimpleName() + "] " + message);
    }

    public void logClaudeCodeInstanceInput(String prompt) {
        System.out.println("[INPUT] " + prompt);
    }

    public void logClaudeCodeInstanceOutput(ClaudeCodeResult result) {
        System.out.println("[OUTPUT] " + result.getResult());
    }

    public void logClaudeCodeInstanceRawResponse(String json) {
        // For example skip it, or store it: it holds every message of the run
    }

};

ProcessService processService = new ProcessService(logService);

ClaudeCodeInstance claude = new ClaudeCodeInstance(
        logService,
        processService,
        "opus",      // model: an alias such as "opus" or "sonnet", or a full model name
        "medium",    // effort: "low", "medium", "high", "xhigh" or "max", depending on the model
        1000,        // most turns per prompt
        100.0,       // highest cost per prompt in USD, by Claude Code's own estimate
        Path.of("claude-settings.json").toAbsolutePath().toString()
);

ClaudeCodeResult response = claude.prompt("Reply with just pong");
String answer = response.getResult();     // "pong"
boolean failed = response.isError();      // false

ClaudeCodeResult next = claude.prompt("What did you just reply?");   // same conversation
```

- `prompt(...)` blocks until the run is done. Prompts on one instance run one at a time.
- A failed run (such as hitting the turn limit) is still returned, with `isError()` true and the reason in `getErrors()`. Only a run that printed no JSON at all (`claude` missing from the `PATH`, a crash) throws a `BertilException`.
- `ClaudeCodeResult` also has `getSubtype()`, `getSessionID()`, `getNumTurns()`, `getDurationMS()` and `getTotalCostUSD()`.
- Everything is logged through the `LogServiceInterface` you pass in, and you implement all of it: `log(Class, String)` for plain messages (the version at startup, command lines, a summary of each run), and `logClaudeCodeInstanceInput(String)`, `logClaudeCodeInstanceOutput(ClaudeCodeResult)` and `logClaudeCodeInstanceRawResponse(String)`, which get the data itself, so you can store or show it as you like.

## Requirements

The `claude` CLI must be on the `PATH`, and Claude Code must be able to authenticate. The `claude` process inherits the Java program's environment, so with `ANTHROPIC_API_KEY` set it uses that key; without it, it uses the machine's own Claude login. Every prompt uses real Claude usage.

## Building

There is no build tool. The dependencies are plain jars under `libs/`, and every jar in every folder must be on the classpath (Linux or macOS; on Windows, separate the classpath with `;`):

```sh
CP="libs/gson/*"
javac -encoding UTF-8 -d out -cp "$CP" $(find src -name "*.java")
```

`src/bertil/claudewrapper/test/MainTests.java` is a small end-to-end test against the real `claude` CLI (it uses real usage). After compiling, run it from the repository root:

```sh
java -cp "out:$CP" bertil.claudewrapper.test.MainTests
```

| Folder                       | Jars                   | Used for                 |
|------------------------------|------------------------|--------------------------|
| `libs/gson/`                 | `gson-2.8.5`           | JSON                     |

Gson is under the Apache License 2.0; its license file is next to the jar.

## Permissions

`claude-settings.json` decides what Claude Code may do, and only that file applies: the machine's personal Claude settings are skipped (`--setting-sources project`). Nobody can answer a permission prompt, so the default file uses auto mode, where a classifier checks each action before it runs; risky actions are denied and listed under `permission_denials` in the JSON passed to `logClaudeCodeInstanceRawResponse`.

The file in this repository is a default example for a disposable container, not a finished policy:

- **`autoMode.environment`** describes the environment to the classifier. Setting it replaces the whole default list, so keep the entries you don't change. `claude --settings "$PWD/claude-settings.json" --setting-sources project auto-mode config` prints what is in effect.
- **`permissions.allow`** lists tools that skip the classifier. Keep it to read-only tools; allowing `Bash` or `WebFetch` would turn the check off for them.
- **`permissions.deny`** blocks things outright. The default denies reading Claude Code's own login file.

## Claude Code terms

This library does not include Claude Code: you install it yourself, and your use of it is governed by Anthropic's terms, not by this project's license. Read Anthropic's [legal and compliance page for Claude Code](https://code.claude.com/docs/en/legal-and-compliance). In short, as of this writing:

- **Use an API key or a cloud provider for anything deployed.** Anthropic does not allow routing requests through personal Free, Pro, Max or Ultra plan credentials on behalf of others.
- **Shipping Claude Code inside something you distribute** requires agreeing to Anthropic's Commercial Terms of Service.
- **All use is subject to the [Anthropic Usage Policy](https://www.anthropic.com/legal/aup).**

This is an independent project, not made, endorsed or supported by Anthropic. Claude and Claude Code are trademarks of Anthropic.

## License

Released under the [MIT License](LICENSE.md). Gson, checked in under `libs/gson/`, keeps its own license, the Apache License 2.0.
