package com.buildproof.judge0;

/** One execution result, already decoded. Judge0 status ids: 3 ok, 5 TLE, 6 compile error, 7-12/14 runtime, 13 internal. */
public record Judge0Result(int statusId, String statusDescription, String stdout, String stderr,
                           String compileOutput, String message, Integer timeMs, Integer memoryKb) {}
