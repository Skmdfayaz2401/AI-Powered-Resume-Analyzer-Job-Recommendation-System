package com.careerfit.config;

import com.careerfit.entity.*;
import com.careerfit.repository.JobRepository;
import com.careerfit.repository.UserRepository;
import com.careerfit.service.SkillService;
import com.careerfit.service.SkillService.SkillInput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final JobRepository jobRepository;
    private final SkillService skillService;
    private final PasswordEncoder passwordEncoder;
    private final boolean seedEnabled;
    private final String adminEmail;
    private final String adminPassword;

    public DataInitializer(
        UserRepository userRepository,
        JobRepository jobRepository,
        SkillService skillService,
        PasswordEncoder passwordEncoder,
        @Value("${app.seed.enabled:true}") boolean seedEnabled,
        @Value("${app.seed.admin-email:admin@careerfit.local}") String adminEmail,
        @Value("${app.seed.admin-password:Admin@12345}") String adminPassword
    ) {
        this.userRepository = userRepository;
        this.jobRepository = jobRepository;
        this.skillService = skillService;
        this.passwordEncoder = passwordEncoder;
        this.seedEnabled = seedEnabled;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled) {
            return;
        }

        User admin = userRepository.findByEmailIgnoreCase(adminEmail)
            .orElseGet(() -> {
                User created = new User();
                created.setFullName("System Administrator");
                created.setEmail(adminEmail);
                created.setPasswordHash(passwordEncoder.encode(adminPassword));
                created.setRole(Role.ADMIN);
                created.setHeadline("Platform & Recruiting Operations");
                created.setYearsOfExperience(6);
                created.setActive(true);
                log.info("Seeded default admin account: {}", adminEmail);
                return userRepository.save(created);
            });

        if (jobRepository.count() == 0) {
            seedInitialJobs(admin);
            log.info("Seeded initial job listings into database");
        }
    }

    private void seedInitialJobs(User admin) {
        List<Job> jobs = List.of(
            buildJob(
                admin,
                "Java Backend Engineer",
                "FinLedger Technologies",
                "Bengaluru, India",
                EmploymentType.FULL_TIME,
                ExperienceLevel.MID,
                3,
                "16 - 24 LPA",
                "Design and maintain high-throughput REST APIs using Java 21, Spring Boot, Spring Security, and MySQL. Work closely with product engineers on transactional billing services, query optimization, and automated integration testing.",
                List.of(
                    new SkillInput("Java", SkillCategory.LANGUAGE),
                    new SkillInput("Spring Boot", SkillCategory.FRAMEWORK),
                    new SkillInput("Spring Security", SkillCategory.FRAMEWORK),
                    new SkillInput("MySQL", SkillCategory.DATABASE),
                    new SkillInput("REST API", SkillCategory.CONCEPT),
                    new SkillInput("Docker", SkillCategory.CLOUD)
                )
            ),
            buildJob(
                admin,
                "Full-Stack Engineer (React & Spring Boot)",
                "Northstar Cloud Systems",
                "Hyderabad, India",
                EmploymentType.FULL_TIME,
                ExperienceLevel.MID,
                2,
                "14 - 22 LPA",
                "Build customer-facing analytics workflows with React.js and Java Spring Boot microservices. Responsible for clean component architecture, JWT-secured endpoints, relational schema design, and CI/CD delivery.",
                List.of(
                    new SkillInput("Java", SkillCategory.LANGUAGE),
                    new SkillInput("Spring Boot", SkillCategory.FRAMEWORK),
                    new SkillInput("React", SkillCategory.FRAMEWORK),
                    new SkillInput("JavaScript", SkillCategory.LANGUAGE),
                    new SkillInput("MySQL", SkillCategory.DATABASE),
                    new SkillInput("Git", SkillCategory.TOOL)
                )
            ),
            buildJob(
                admin,
                "Associate Software Engineer (Java)",
                "Vertex Commerce",
                "Pune, India",
                EmploymentType.FULL_TIME,
                ExperienceLevel.ENTRY,
                0,
                "7 - 10 LPA",
                "Join our order-fulfillment backend team to build reliable Spring Boot endpoints, write JUnit tests, and learn production observability on MySQL and Linux.",
                List.of(
                    new SkillInput("Java", SkillCategory.LANGUAGE),
                    new SkillInput("Spring Boot", SkillCategory.FRAMEWORK),
                    new SkillInput("SQL", SkillCategory.DATABASE),
                    new SkillInput("Git", SkillCategory.TOOL),
                    new SkillInput("JUnit", SkillCategory.TOOL)
                )
            ),
            buildJob(
                admin,
                "Frontend React Engineer",
                "ClearView Analytics",
                "Remote",
                EmploymentType.REMOTE,
                ExperienceLevel.MID,
                2,
                "12 - 18 LPA",
                "Own responsive enterprise dashboards in React.js, HTML5, and modern CSS. Collaborate with backend teams to integrate paginated REST APIs and maintain accessible UI components.",
                List.of(
                    new SkillInput("React", SkillCategory.FRAMEWORK),
                    new SkillInput("JavaScript", SkillCategory.LANGUAGE),
                    new SkillInput("TypeScript", SkillCategory.LANGUAGE),
                    new SkillInput("HTML", SkillCategory.LANGUAGE),
                    new SkillInput("CSS", SkillCategory.LANGUAGE),
                    new SkillInput("REST API", SkillCategory.CONCEPT)
                )
            ),
            buildJob(
                admin,
                "Senior Platform & Cloud Engineer",
                "Aether Infra Labs",
                "Bengaluru, India",
                EmploymentType.FULL_TIME,
                ExperienceLevel.SENIOR,
                5,
                "28 - 40 LPA",
                "Architect containerized Java and Python services on AWS and Kubernetes. Drive database reliability, automated deployments, and security hardening across multi-region clusters.",
                List.of(
                    new SkillInput("Java", SkillCategory.LANGUAGE),
                    new SkillInput("Docker", SkillCategory.CLOUD),
                    new SkillInput("Kubernetes", SkillCategory.CLOUD),
                    new SkillInput("AWS", SkillCategory.CLOUD),
                    new SkillInput("PostgreSQL", SkillCategory.DATABASE),
                    new SkillInput("Terraform", SkillCategory.TOOL)
                )
            )
        );
        jobRepository.saveAll(jobs);
    }

    private Job buildJob(
        User admin,
        String title,
        String company,
        String location,
        EmploymentType employmentType,
        ExperienceLevel experienceLevel,
        int minYears,
        String salaryRange,
        String description,
        List<SkillInput> requiredSkillInputs
    ) {
        Job job = new Job();
        job.setTitle(title);
        job.setCompany(company);
        job.setLocation(location);
        job.setEmploymentType(employmentType);
        job.setExperienceLevel(experienceLevel);
        job.setMinYearsExperience(minYears);
        job.setSalaryRange(salaryRange);
        job.setDescription(description);
        job.setActive(true);
        job.setCreatedBy(admin);
        Set<Skill> skills = skillService.resolveSkills(requiredSkillInputs);
        job.setRequiredSkills(skills);
        return job;
    }
}
