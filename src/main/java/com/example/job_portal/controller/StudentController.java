package com.example.job_portal.controller;

import com.example.job_portal.entity.Application;
import com.example.job_portal.entity.ApplicationStatus;
import com.example.job_portal.entity.Job;
import com.example.job_portal.entity.User;
import com.example.job_portal.repository.ApplicationRepository;
import com.example.job_portal.repository.JobRepository;
import com.example.job_portal.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@Controller
@RequestMapping("/student")
public class StudentController {

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    private static String UPLOAD_DIR = "uploads/";

    private User getAuthenticatedUser(Authentication authentication) {
        return userRepository.findByUsername(authentication.getName()).orElseThrow();
    }

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(name = "keyword", required = false) String keyword, Model model, Authentication authentication) {
        List<Job> jobs;
        if (keyword != null && !keyword.isEmpty()) {
            jobs = jobRepository.searchJobs(keyword);
            model.addAttribute("keyword", keyword);
        } else {
            jobs = jobRepository.findAll();
        }
        model.addAttribute("jobs", jobs);
        return "student/dashboard";
    }

    @GetMapping("/profile")
    public String profile(Model model, Authentication authentication) {
        User student = getAuthenticatedUser(authentication);
        model.addAttribute("user", student);
        return "student/profile";
    }

    @PostMapping("/profile/uploadResume")
    public String uploadResume(@RequestParam("resume") MultipartFile file, Authentication authentication) {
        if (file.isEmpty()) {
            return "redirect:/student/profile?error=empty";
        }
        try {
            User student = getAuthenticatedUser(authentication);
            Path uploadPath = Paths.get(UPLOAD_DIR);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            String fileName = student.getId() + "_" + file.getOriginalFilename();
            Path filePath = uploadPath.resolve(fileName);
            Files.write(filePath, file.getBytes());

            student.setResumePath(fileName);
            userRepository.save(student);

        } catch (IOException e) {
            e.printStackTrace();
            return "redirect:/student/profile?error=upload";
        }
        return "redirect:/student/profile?success";
    }

    @GetMapping("/job/{id}")
    public String viewJobDetails(@PathVariable("id") Long id, Model model, Authentication authentication) {
        Job job = jobRepository.findById(id).orElseThrow();
        User student = getAuthenticatedUser(authentication);
        boolean alreadyApplied = applicationRepository.findByJobAndApplicant(job, student).isPresent();
        
        model.addAttribute("job", job);
        model.addAttribute("alreadyApplied", alreadyApplied);
        return "student/job-details";
    }

    @PostMapping("/job/apply/{id}")
    public String applyForJob(@PathVariable("id") Long id, Authentication authentication) {
        User student = getAuthenticatedUser(authentication);
        if (student.getResumePath() == null || student.getResumePath().isEmpty()) {
            return "redirect:/student/job/" + id + "?error=noresume";
        }

        Job job = jobRepository.findById(id).orElseThrow();
        if (applicationRepository.findByJobAndApplicant(job, student).isEmpty()) {
            Application application = new Application();
            application.setJob(job);
            application.setApplicant(student);
            application.setStatus(ApplicationStatus.PENDING);
            applicationRepository.save(application);
        }

        return "redirect:/student/applications?success";
    }

    @GetMapping("/applications")
    public String myApplications(Model model, Authentication authentication) {
        User student = getAuthenticatedUser(authentication);
        List<Application> applications = applicationRepository.findByApplicant(student);
        model.addAttribute("applications", applications);
        return "student/applications";
    }
}
