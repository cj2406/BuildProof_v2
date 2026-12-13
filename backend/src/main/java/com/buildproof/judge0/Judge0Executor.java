package com.buildproof.judge0;

import com.buildproof.domain.Language;

/** Seam for tests: the only thing the rest of the app needs from Judge0. */
public interface Judge0Executor {
    Judge0Result execute(Language language, String sourceCode, String stdin);
}
