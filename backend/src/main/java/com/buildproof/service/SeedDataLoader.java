package com.buildproof.service;

import com.buildproof.domain.Task;
import com.buildproof.domain.TestCase;
import com.buildproof.domain.Track;
import com.buildproof.repo.TaskRepository;
import com.buildproof.repo.TrackRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Optional demo content (SEED_SAMPLE_DATA=true). Only runs when there are no Tracks at all. */
@Component
@ConditionalOnProperty(prefix = "app", name = "seed-sample-data", havingValue = "true")
public class SeedDataLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDataLoader.class);

    private final TrackRepository tracks;
    private final TaskRepository tasks;

    public SeedDataLoader(TrackRepository tracks, TaskRepository tasks) {
        this.tracks = tracks;
        this.tasks = tasks;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (tracks.count() > 0) return;
        Track track = tracks.save(new Track("Programming Basics",
                "Read input, do a little logic, print the answer. A gentle start in Java, JavaScript or Python."));

        Task greet = new Task(track, "Greet by name",
                "Read one line containing a name and print `Hello, <name>!`\n\nExample: for the input `Ada` print `Hello, Ada!`", 1);
        addTest(greet, 1, "Ada", "Hello, Ada!", false);
        addTest(greet, 2, "World", "Hello, World!", false);
        addTest(greet, 3, "Grace Hopper", "Hello, Grace Hopper!", true);
        addTest(greet, 4, "x", "Hello, x!", true);
        tasks.save(greet);

        Task sum = new Task(track, "Sum two numbers",
                "The input is one line with two integers separated by a space. Print their sum.", 2);
        addTest(sum, 1, "3 4", "7", false);
        addTest(sum, 2, "10 -2", "8", false);
        addTest(sum, 3, "0 0", "0", true);
        addTest(sum, 4, "1000000 2000000", "3000000", true);
        tasks.save(sum);

        Task fizz = new Task(track, "FizzBuzz",
                "Read an integer n. Print the numbers from 1 to n, one per line, but print `Fizz` for multiples of 3, "
                        + "`Buzz` for multiples of 5 and `FizzBuzz` for multiples of both.", 3);
        addTest(fizz, 1, "5", "1\n2\nFizz\n4\nBuzz", false);
        addTest(fizz, 2, "15", "1\n2\nFizz\n4\nBuzz\nFizz\n7\n8\nFizz\nBuzz\n11\nFizz\n13\n14\nFizzBuzz", true);
        addTest(fizz, 3, "1", "1", true);
        tasks.save(fizz);

        log.info("Seeded sample Track with 3 Tasks");
    }

    private static void addTest(Task task, int position, String input, String expected, boolean hidden) {
        task.getTestCases().add(new TestCase(task, position, input, expected, hidden));
    }
}
