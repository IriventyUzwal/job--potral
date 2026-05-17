package com.example.job_portal.controller;

import com.example.job_portal.entity.Application;
import com.example.job_portal.entity.ApplicationStatus;
import com.example.job_portal.entity.Job;
import com.example.job_portal.entity.User;
import com.example.job_portal.repository.ApplicationRepository;
import com.example.job_portal.repository.JobRepository;
import com.example.job_portal.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/employer")
public class EmployerController {

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    private User getAuthenticatedUser(Authentication authentication) {
        return userRepository.findByUsername(authentication.getName()).orElseThrow();
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model, Authentication authentication) {
        User employer = getAuthenticatedUser(authentication);
        List<Job> postedJobs = jobRepository.findByEmployer(employer);
        
        long totalApplications = postedJobs.stream().mapToLong(j -> j.getApplications().size()).sum();

        model.addAttribute("jobs", postedJobs);
        model.addAttribute("totalJobs", postedJobs.size());
        model.addAttribute("totalApplications", totalApplications);
        return "employer/dashboard";
    }

    @GetMapping("/job/post")
    public String showPostJobForm(Model model) {
        model.addAttribute("job", new Job());
        return "employer/post-job";
    }

    @PostMapping("/job/post")
    public String postJob(@Valid @ModelAttribute("job") Job job, BindingResult result, Authentication authentication) {
        if (result.hasErrors()) {
            return "employer/post-job";
        }
        User employer = getAuthenticatedUser(authentication);
        job.setEmployer(employer);
        jobRepository.save(job);
        return "redirect:/employer/dashboard?success";
    }

    @GetMapping("/job/edit/{id}")
    public String showEditJobForm(@PathVariable("id") Long id, Model model, Authentication authentication) {
        Job job = jobRepository.findById(id).orElseThrow();
        if (!job.getEmployer().getUsername().equals(authentication.getName())) {
            return "redirect:/employer/dashboard";
        }
        model.addAttribute("job", job);
        return "employer/edit-job";
    }

    @PostMapping("/job/edit/{id}")
    public String editJob(@PathVariable("id") Long id, @Valid @ModelAttribute("job") Job updatedJob, BindingResult result, Authentication authentication) {
        if (result.hasErrors()) {
            return "employer/edit-job";
        }
        Job job = jobRepository.findById(id).orElseThrow();
        if (!job.getEmployer().getUsername().equals(authentication.getName())) {
            return "redirect:/employer/dashboard";
        }
        
        job.setTitle(updatedJob.getTitle());
        job.setDescription(updatedJob.getDescription());
        job.setCategory(updatedJob.getCategory());
        job.setLocation(updatedJob.getLocation());
        job.setSalary(updatedJob.getSalary());
        job.setSkillsRequired(updatedJob.getSkillsRequired());
        
        jobRepository.save(job);
        return "redirect:/employer/dashboard?updated";
    }

    @GetMapping("/job/delete/{id}")
    public String deleteJob(@PathVariable("id") Long id, Authentication authentication) {
        Job job = jobRepository.findById(id).orElseThrow();
        if (job.getEmployer().getUsername().equals(authentication.getName())) {
            jobRepository.delete(job);
        }
        return "redirect:/employer/dashboard?deleted";
    }

    @GetMapping("/job/{id}/applicants")
    public String viewApplicants(@PathVariable("id") Long id, Model model, Authentication authentication) {
        Job job = jobRepository.findById(id).orElseThrow();
        if (!job.getEmployer().getUsername().equals(authentication.getName())) {
            return "redirect:/employer/dashboard";
        }
        List<Application> applications = applicationRepository.findByJob(job);
        model.addAttribute("job", job);
        model.addAttribute("applications", applications);
        return "employer/view-applicants";
    }

    @PostMapping("/application/{id}/status")
    public String updateApplicationStatus(@PathVariable("id") Long id, @RequestParam("status") ApplicationStatus status, Authentication authentication) {
        Application application = applicationRepository.findById(id).orElseThrow();
        if (application.getJob().getEmployer().getUsername().equals(authentication.getName())) {
            application.setStatus(status);
            applicationRepository.save(application);
        }
        return "redirect:/employer/job/" + application.getJob().getId() + "/applicants";
    }
}
