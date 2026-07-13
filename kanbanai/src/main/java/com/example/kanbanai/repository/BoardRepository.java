package com.example.kanbanai.repository;

import com.example.kanbanai.entity.Board;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BoardRepository extends JpaRepository<Board, Long> {

    List<Board> findByOwner_Id(Long ownerId);
}