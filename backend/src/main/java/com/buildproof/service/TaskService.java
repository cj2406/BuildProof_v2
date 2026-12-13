package com.buildproof.service;

import com.buildproof.config.AppProperties;
import com.buildproof.domain.Language;
import com.buildproof.domain.StarterCode;
import com.buildproof.domain.Task;
import com.buildproof.domain.TaskStatus;
import com.buildproof.domain.TestCase;
import com.buildproof.domain.Track;
import com.buildproof.dto.TaskDtos.AuthorTaskView;
import com.buildproof.dto.TaskDtos.AuthorTestCase;
import com.buildproof.dto.TaskDtos.SampleTest;
import com.buildproof.dto.TaskDtos.TaskRequest;
import com.buildproof.dto.TaskDtos.TaskView;
import com.buildproof.dto.TaskDtos.TestCaseRequest;
import com.buildproof.repo.TaskRepository;
import com.buildproof.repo.TrackRepository;
import com.buildproof.web.ApiException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {

    private final TaskRepository tasks;
    private final TrackRepository tracks;
    private final ProgressService progress;
    private final AppProperties props;

    public TaskService(TaskRepository tasks, TrackRepository tracks, ProgressService progress,
                       AppProperties props) {
        this.tasks = tasks;
        this.tracks = tracks;
        this.progress = progress;
        this.props = props;
    }

    /** Languages that are both known to the app and configured with a Judge0 id. */
    public List<Language> supportedLanguages() {
        List<Language> out = new ArrayList<>();
        for (Language l : Language.values()) {
            if (props.judge0().languageIds().containsKey(l.getId())) out.add(l);
        }
        return out;
    }

    public Language parseLanguage(String id) {
        Language l = Language.fromId(id).orElse(null);
        if (l == null || !supportedLanguages().contains(l)) {
            throw ApiException.badRequest("language", "Unsupported language: " + id);
        }
        return l;
    }

    @Transactional(readOnly = true)
    public TaskView view(UUID taskId, UUID userId) {
        Task task = tasks.findWithTrackById(taskId).orElseThrow(() -> ApiException.notFound("Task"));
        Track track = task.getTrack();
        List<Task> siblings = tasks.findByTrackIdOrderByPositionAsc(track.getId());
        int idx = 0;
        for (int i = 0; i < siblings.size(); i++) {
            if (siblings.get(i).getId().equals(taskId)) idx = i;
        }
        UUID prev = idx > 0 ? siblings.get(idx - 1).getId() : null;
        UUID next = idx < siblings.size() - 1 ? siblings.get(idx + 1).getId() : null;
        TaskStatus status = progress.taskStatuses(userId, track.getId(), siblings).get(taskId);

        List<SampleTest> samples = new ArrayList<>();
        int hidden = 0;
        for (TestCase tc : task.getTestCases()) {
            if (tc.isHidden()) hidden++;
            else samples.add(new SampleTest(tc.getInput(), tc.getExpectedOutput()));
        }
        List<Language> langs = supportedLanguages();
        return new TaskView(task.getId(), track.getId(), track.getName(), task.getTitle(), task.getInstructions(),
                task.getPosition(), langs.stream().map(Language::getId).toList(), starterMap(task, langs),
                samples, hidden, status, prev, next);
    }

    /** Full view for authors, including hidden test cases. */
    @Transactional(readOnly = true)
    public AuthorTaskView authorView(UUID taskId) {
        Task task = tasks.findWithTrackById(taskId).orElseThrow(() -> ApiException.notFound("Task"));
        List<AuthorTestCase> cases = task.getTestCases().stream()
                .map(tc -> new AuthorTestCase(tc.getInput(), tc.getExpectedOutput(), tc.isHidden())).toList();
        return new AuthorTaskView(task.getId(), task.getTrack().getId(), task.getTrack().getName(),
                task.getTitle(), task.getInstructions(), task.getPosition(),
                starterMap(task, supportedLanguages()), cases);
    }

    @Transactional
    public AuthorTaskView create(UUID trackId, TaskRequest req) {
        Track track = tracks.findById(trackId).orElseThrow(() -> ApiException.notFound("Track"));
        Map<Language, String> starters = validateStarters(req);
        validateTests(req);
        Task task = new Task(track, req.title().trim(), req.instructions(), tasks.findMaxPosition(trackId) + 1);
        applyStarters(task, starters);
        applyTests(task, req.testCases());
        tasks.save(task);
        return authorView(task.getId());
    }

    @Transactional
    public AuthorTaskView update(UUID taskId, TaskRequest req) {
        Task task = tasks.findById(taskId).orElseThrow(() -> ApiException.notFound("Task"));
        Map<Language, String> starters = validateStarters(req);
        validateTests(req);
        task.setTitle(req.title().trim());
        task.setInstructions(req.instructions());
        applyStarters(task, starters);
        applyTests(task, req.testCases());
        tasks.flush();
        return authorView(taskId);
    }

    @Transactional
    public void delete(UUID taskId) {
        Task task = tasks.findById(taskId).orElseThrow(() -> ApiException.notFound("Task"));
        tasks.delete(task);
    }

    // ---- helpers -------------------------------------------------------------------------------------------

    private Map<String, String> starterMap(Task task, List<Language> langs) {
        Map<Language, String> stored = new EnumMap<>(Language.class);
        task.getStarterCode().forEach(sc -> stored.put(sc.getLanguage(), sc.getCode()));
        Map<String, String> out = new LinkedHashMap<>();
        for (Language l : langs) {
            out.put(l.getId(), stored.getOrDefault(l, StarterTemplates.defaultFor(l)));
        }
        return out;
    }

    /** Blank starter code is treated as "use the default template" and is not stored. */
    private Map<Language, String> validateStarters(TaskRequest req) {
        Map<Language, String> out = new EnumMap<>(Language.class);
        if (req.starterCode() == null) return out;
        for (Map.Entry<String, String> e : req.starterCode().entrySet()) {
            Language l = Language.fromId(e.getKey()).orElse(null);
            if (l == null || !supportedLanguages().contains(l)) {
                throw ApiException.badRequest("starterCode", "Unsupported language: " + e.getKey());
            }
            if (e.getValue() != null && !e.getValue().isBlank()) out.put(l, e.getValue());
        }
        return out;
    }

    private void validateTests(TaskRequest req) {
        boolean anyVisible = req.testCases().stream().anyMatch(t -> !t.hidden());
        if (!anyVisible) {
            throw ApiException.badRequest("testCases",
                    "Add at least one visible test case so learners have an example");
        }
    }

    /** Edits in place (update/remove/add) so the unique (task, language) key is never violated mid-flush. */
    private void applyStarters(Task task, Map<Language, String> wanted) {
        Map<Language, String> remaining = new EnumMap<>(Language.class);
        remaining.putAll(wanted);
        task.getStarterCode().removeIf(sc -> !wanted.containsKey(sc.getLanguage()));
        for (StarterCode sc : task.getStarterCode()) {
            sc.setCode(wanted.get(sc.getLanguage()));
            remaining.remove(sc.getLanguage());
        }
        for (Map.Entry<Language, String> e : remaining.entrySet()) {
            task.getStarterCode().add(new StarterCode(task, e.getKey(), e.getValue()));
        }
    }

    private void applyTests(Task task, List<TestCaseRequest> requested) {
        task.getTestCases().clear();
        int pos = 1;
        for (TestCaseRequest r : requested) {
            task.getTestCases().add(new TestCase(task, pos++, r.input(), r.expectedOutput(), r.hidden()));
        }
    }
}
