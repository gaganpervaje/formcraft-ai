package com.formcraft.seed;

import com.formcraft.entity.Answer;
import com.formcraft.entity.Form;
import com.formcraft.entity.Question;
import com.formcraft.entity.QuestionType;
import com.formcraft.entity.Submission;
import com.formcraft.repository.FormRepository;
import com.formcraft.service.JsonCodecHelper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Seeds one styled sample form with 5 complete responses from distinct email addresses on first run.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final String SAMPLE_BANNER_SVG = "data:image/svg+xml;utf8,"
            + "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 1200 320'>"
            + "<defs><linearGradient id='g' x1='0' y1='0' x2='1' y2='1'>"
            + "<stop offset='0%25' stop-color='%230f172a'/>"
            + "<stop offset='50%25' stop-color='%232563eb'/>"
            + "<stop offset='100%25' stop-color='%2306b6d4'/>"
            + "</linearGradient></defs>"
            + "<rect width='1200' height='320' fill='url(%23g)'/>"
            + "<circle cx='180' cy='90' r='140' fill='%23ffffff' fill-opacity='0.09'/>"
            + "<circle cx='1030' cy='250' r='190' fill='%2338bdf8' fill-opacity='0.18'/>"
            + "<path d='M0 260 Q 350 180 720 240 T 1200 200 L 1200 320 L 0 320 Z' fill='%23ffffff' fill-opacity='0.12'/>"
            + "</svg>";

    private final FormRepository formRepository;
    private final JsonCodecHelper jsonCodec;

    public DataSeeder(FormRepository formRepository, JsonCodecHelper jsonCodec) {
        this.formRepository = formRepository;
        this.jsonCodec = jsonCodec;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (formRepository.count() > 0) {
            return;
        }

        String themeJson = jsonCodec.writeJson(new SeedTheme(
                "ocean-gradient",
                "gradient",
                "#eff6ff",
                "linear-gradient(135deg, #0f172a 0%, #1e3a8a 48%, #0284c7 100%)",
                "",
                "#ffffff",
                "#0f172a",
                "#475569",
                "#2563eb",
                "Poppins",
                "rounded-elevated",
                SAMPLE_BANNER_SVG,
                0.28
        ));

        Form form = new Form();
        form.setSlug("campus-hackathon-2026");
        form.setTitle("Global Campus Hackathon 2026 — Registration & Tracks");
        form.setDescription("Reserve your spot for our 36-hour build sprint! Pick your competition track, share your stack, and tell us what you want to launch.");
        form.setCollectEmail(true);
        form.setThemeJson(themeJson);

        Question q1 = createQuestion(
                "Full Name",
                QuestionType.SHORT_TEXT,
                List.of(),
                true,
                0
        );
        Question q2 = createQuestion(
                "Primary Competition Track",
                QuestionType.DROPDOWN,
                List.of("AI & Autonomous Agents", "FinTech & Security", "Climate & Sustainability", "Developer Tools"),
                true,
                1
        );
        Question q3 = createQuestion(
                "Hackathon Experience Level",
                QuestionType.MCQ,
                List.of("First-time Hacker", "Intermediate (1-3 Hackathons)", "Veteran Builder (4+)"),
                true,
                2
        );
        Question q4 = createQuestion(
                "Core Technologies You Plan to Use",
                QuestionType.CHECKBOX,
                List.of("Angular", "Spring Boot", "MySQL", "Gemini AI API", "Python"),
                true,
                3
        );
        Question q5 = createQuestion(
                "Confidence in Shipping a Live Demo in 36 Hours",
                QuestionType.RATING_1_TO_5,
                List.of(),
                true,
                4
        );
        Question q6 = createQuestion(
                "Project Pitch — What Problem Are You Solving?",
                QuestionType.LONG_TEXT,
                List.of(),
                true,
                5
        );
        Question q7 = createQuestion(
                "Teammate Contact Email (optional)",
                QuestionType.EMAIL,
                List.of(),
                false,
                6
        );

        List.of(q1, q2, q3, q4, q5, q6, q7).forEach(form::addQuestion);

        Instant now = Instant.now();

        form.addSubmission(buildSubmission(
                "aarav.sharma@campus.edu",
                now.minus(4, ChronoUnit.DAYS),
                List.of(
                        new QuestionAnswer(q1, "Aarav Sharma"),
                        new QuestionAnswer(q2, "AI & Autonomous Agents"),
                        new QuestionAnswer(q3, "Intermediate (1-3 Hackathons)"),
                        new QuestionAnswer(q4, jsonCodec.writeJson(List.of("Angular", "Spring Boot", "MySQL", "Gemini AI API"))),
                        new QuestionAnswer(q5, "5"),
                        new QuestionAnswer(q6, "Building an AI-assisted accessibility auditor that turns live web apps into structured WCAG fix PRs."),
                        new QuestionAnswer(q7, "neha.k@campus.edu")
                )
        ));

        form.addSubmission(buildSubmission(
                "maya.lin@techmail.org",
                now.minus(3, ChronoUnit.DAYS),
                List.of(
                        new QuestionAnswer(q1, "Maya Lin"),
                        new QuestionAnswer(q2, "Climate & Sustainability"),
                        new QuestionAnswer(q3, "First-time Hacker"),
                        new QuestionAnswer(q4, jsonCodec.writeJson(List.of("Angular", "Python", "Gemini AI API"))),
                        new QuestionAnswer(q5, "4"),
                        new QuestionAnswer(q6, "Smart campus energy dashboard forecasting HVAC waste from weather and classroom schedules.")
                )
        ));

        form.addSubmission(buildSubmission(
                "liam.oconnor@devhub.io",
                now.minus(2, ChronoUnit.DAYS),
                List.of(
                        new QuestionAnswer(q1, "Liam O'Connor"),
                        new QuestionAnswer(q2, "Developer Tools"),
                        new QuestionAnswer(q3, "Veteran Builder (4+)"),
                        new QuestionAnswer(q4, jsonCodec.writeJson(List.of("Spring Boot", "MySQL", "Python"))),
                        new QuestionAnswer(q5, "5"),
                        new QuestionAnswer(q6, "Zero-config API contract regression runner that snapshots database state transitions in CI."),
                        new QuestionAnswer(q7, "claire.dev@devhub.io")
                )
        ));

        form.addSubmission(buildSubmission(
                "priya.nair@innovate.ac.in",
                now.minus(1, ChronoUnit.DAYS),
                List.of(
                        new QuestionAnswer(q1, "Priya Nair"),
                        new QuestionAnswer(q2, "AI & Autonomous Agents"),
                        new QuestionAnswer(q3, "Intermediate (1-3 Hackathons)"),
                        new QuestionAnswer(q4, jsonCodec.writeJson(List.of("Angular", "Spring Boot", "Gemini AI API"))),
                        new QuestionAnswer(q5, "4"),
                        new QuestionAnswer(q6, "Multilingual voice-to-form intake assistant for rural health clinics with instant triage summaries.")
                )
        ));

        form.addSubmission(buildSubmission(
                "sofia.martinez@builders.co",
                now.minus(6, ChronoUnit.HOURS),
                List.of(
                        new QuestionAnswer(q1, "Sofia Martinez"),
                        new QuestionAnswer(q2, "FinTech & Security"),
                        new QuestionAnswer(q3, "Intermediate (1-3 Hackathons)"),
                        new QuestionAnswer(q4, jsonCodec.writeJson(List.of("Spring Boot", "MySQL", "Angular"))),
                        new QuestionAnswer(q5, "3"),
                        new QuestionAnswer(q6, "Real-time phishing link and invoice anomaly detector designed for university clubs and small nonprofits."),
                        new QuestionAnswer(q7, "mateo.r@builders.co")
                )
        ));

        formRepository.save(form);
    }

    private Question createQuestion(
            String text,
            QuestionType type,
            List<String> options,
            boolean required,
            int orderIndex
    ) {
        Question q = new Question();
        q.setQuestionText(text);
        q.setType(type);
        q.setOptionsJson(jsonCodec.writeJson(options));
        q.setRequired(required);
        q.setOrderIndex(orderIndex);
        return q;
    }

    private Submission buildSubmission(String email, Instant submittedAt, List<QuestionAnswer> items) {
        Submission submission = new Submission();
        submission.setRespondentEmail(email);
        submission.setSubmittedAt(submittedAt);
        for (QuestionAnswer item : items) {
            Answer answer = new Answer();
            answer.setQuestion(item.question());
            answer.setAnswerValue(item.value());
            submission.addAnswer(answer);
        }
        return submission;
    }

    private record QuestionAnswer(Question question, String value) {
    }

    private record SeedTheme(
            String preset,
            String backgroundType,
            String backgroundColor,
            String backgroundGradient,
            String backgroundImageUrl,
            String cardColor,
            String textColor,
            String mutedTextColor,
            String accentColor,
            String fontFamily,
            String cardStyle,
            String bannerUrl,
            double bannerOverlayOpacity
    ) {
    }
}
