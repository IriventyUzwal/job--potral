package com.example.job_portal.repository;

import com.example.job_portal.entity.Application;
import com.example.job_portal.entity.Job;
import com.example.job_portal.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    List<Application> findByApplicant(User applicant);
    List<Application> findByJob(Job job);
    Optional<Application> findByJobAndApplicant(Job job, User applicant);
}
