package com.unibasel.mmir;

public class Main {
    public static void main(String[] args) {
        MovieSearchApp app = new MovieSearchApp();

        if (args.length == 0) {
            // Interactive mode
            app.runInteractiveMode();
        } else {
            // CLI mode
            app.runCommandLineMode(args);
        }
    }
}