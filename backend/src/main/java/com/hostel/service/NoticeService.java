
package com.hostel.service;

import com.hostel.entity.Notice;
import com.hostel.exception.ApiException;
import com.hostel.repository.NoticeRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NoticeService {

    private final NoticeRepository repository;

    @Transactional
    public Notice post(Notice notice, String username) {

        if (notice == null) {
            throw ApiException.bad("Notice details are required");
        }

        if (!StringUtils.hasText(notice.getTitle())
                || !StringUtils.hasText(notice.getContent())) {
            throw ApiException.bad(
                    "Notice title and content are required"
            );
        }

        if (!StringUtils.hasText(username)) {
            throw ApiException.bad("Posted-by username is required");
        }

        notice.setId(null);
        notice.setTitle(notice.getTitle().trim());
        notice.setContent(notice.getContent().trim());
        notice.setPostedBy(username);
        notice.setPostedAt(LocalDateTime.now());

        Notice saved = repository.save(notice);

        log.info("Notice posted by {}", username);

        return saved;
    }

    @Transactional(readOnly = true)
    public List<Notice> all() {
        return repository.findAllByOrderByPostedAtDesc();
    }
}
