package com.theninth.pdf_reader_mineru.repository;

import com.theninth.pdf_reader_mineru.entity.Pdf;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PdfRepository extends JpaRepository<Pdf, Integer> {
    List<Pdf> findByUid(Integer uid);
}
