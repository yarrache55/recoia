package com.recoia.user;

import com.recoia.user.entities.Role;
import com.recoia.user.entities.User;
import com.recoia.user.repositories.UserRepository;
import com.recoia.user.services.UserService;
import net.datafaker.Faker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.*;

/**
 * First start: creates the admin account (always).
 * If recoia.demo-data=true (config-repo/application.properties), it also creates
 * 35 random students (the project asks for at least 30) for the demo.
 * Fixed random seed (42) => same data every time, easier for the demo.
 *
 * Accounts:  admin@recoia.edu / admin123
 *            every student    / student123   (emails are printed in the console)
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final int STUDENT_COUNT = 35;

    /** Same list as src/app/core/programs.ts in the Angular app. */
    private static final List<String> PROGRAMS = List.of(
            // Computer Science
            "Computer Science · Licence 1", "Computer Science · Licence 2", "Computer Science · Licence 3 · ISI", "Computer Science · Licence 3 · SI", "Computer Science · Master 1 · ISII", "Computer Science · Master 1 · ASD", "Computer Science · Master 1 · Réseaux et sécurité",
            // Mathematics
            "Mathematics · Licence 1", "Mathematics · Licence 2 · Mathématiques appliquées", "Mathematics · Licence 2 · Mathématiques", "Mathematics · Licence 3", "Mathematics · Master · Analyse et sciences des données", "Mathematics · Master · Recherche opérationnelle",
            // Sciences de la matière
            "Sciences de la matière · Licence 1", "Sciences de la matière · Licence 2 · Physique", "Sciences de la matière · Licence 2 · Chimie", "Sciences de la matière · Licence 3 · Chimie analytique", "Sciences de la matière · Licence 3 · Chimie pharmaceutique", "Sciences de la matière · Licence 3 · Physique fondamentale", "Sciences de la matière · Licence 3 · Physique énergétique", "Sciences de la matière · Master 1", "Sciences de la matière · Master 2",
            // Architecture
            "Architecture · Licence 1", "Architecture · Licence 2", "Architecture · Licence 3", "Architecture · Master 1", "Architecture · Master 2",
            // Biology
            "Biology · Licence 1", "Biology · Licence 2 · Sciences biologiques", "Biology · Licence 2 · Biotechnologies", "Biology · Licence 2 · Sciences alimentaires", "Biology · Licence 2 · Écologie et environnement", "Biology · Licence 3 · Biochimie", "Biology · Licence 3 · Microbiologie", "Biology · Master 1", "Biology · Master 2");

    private static final List<String> PREFERENCES = List.of(
            "I need books that help me prepare my exams.",
            "I like books with many exercises and solutions.",
            "I prefer simple introductions for beginners.",
            "I need advanced references for my thesis.",
            "I like short books I can read between classes.",
            "I prefer practical books with real examples and projects.",
            "I like books that explain the history of ideas.",
            "I read in English and in French.");

    private final UserRepository userRepository;
    private final UserService userService;

    private final boolean demoData;

    public DataSeeder(UserRepository userRepository, UserService userService,
                      @Value("${recoia.demo-data:false}") boolean demoData) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.demoData = demoData;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) return; // already seeded

        Random random = new Random(42);
        Faker faker = new Faker(Locale.FRENCH, random);

        userRepository.save(User.builder()
                .fullName("RecoIA Admin")
                .email("admin@recoia.edu")
                .passwordHash(userService.getPasswordEncoder().encode("admin123"))
                .role(Role.ADMIN)
                .avatarUrl(UserService.defaultAvatar("admin"))
                .createdAt(LocalDateTime.now())
                .build());

        if (!demoData) {
            System.out.println(">>> user-service: admin created (no demo students: recoia.demo-data=false)");
            return;
        }

        String studentPassword = userService.getPasswordEncoder().encode("student123");
        for (int i = 1; i <= STUDENT_COUNT; i++) {
            String first = faker.name().firstName();
            String last = faker.name().lastName();
            String email = (clean(first) + "." + clean(last) + i + "@student.recoia.edu");

            User student = User.builder()
                    .fullName(first + " " + last)
                    .email(email)
                    .passwordHash(studentPassword)
                    .role(Role.STUDENT)
                    .program(PROGRAMS.get(random.nextInt(PROGRAMS.size())))
                    .interests(randomInterests(random))
                    .preferences(PREFERENCES.get(random.nextInt(PREFERENCES.size())))
                    .avatarUrl(UserService.defaultAvatar(email))
                    .createdAt(LocalDateTime.now().minusDays(random.nextInt(90)))
                    .build();
            userRepository.save(student);
        }
        System.out.println(">>> user-service: 1 admin + " + STUDENT_COUNT + " students created");
        userRepository.findByRole(Role.STUDENT).stream().limit(3)
                .forEach(s -> System.out.println("    example student login: " + s.getEmail() + " / student123"));
    }

    /** 2 to 4 different interests. */
    private Set<String> randomInterests(Random random) {
        List<String> all = new ArrayList<>(UserService.AVAILABLE_INTERESTS);
        Collections.shuffle(all, random);
        return new HashSet<>(all.subList(0, 2 + random.nextInt(3)));
    }

    /** "Hélène" -> "helene" for emails. */
    private String clean(String s) {
        String noAccents = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return noAccents.toLowerCase().replaceAll("[^a-z]", "");
    }
}
