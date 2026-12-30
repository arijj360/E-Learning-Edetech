package com.oralis.userprogress.repository;

import com.oralis.userprogress.entity.Group;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroupRepository extends JpaRepository<Group, Long> {

    List<Group> findByTrainerId(Long trainerId);
}
