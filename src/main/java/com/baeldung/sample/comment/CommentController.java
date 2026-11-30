package com.baeldung.sample.comment;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.baeldung.sample.common.Page;
import com.baeldung.sample.common.PageRequest;
import com.baeldung.sample.common.StatusChangeRequest;

@RestController
@RequestMapping("/api/v1/comments")
public class CommentController {

    private final CommentService service;

    public CommentController(CommentService service) {
        this.service = service;
    }

    @GetMapping
    public Page<CommentResponse> search(
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "page", required = false) Integer page,
            @RequestParam(name = "size", required = false) Integer size,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "direction", required = false) String direction) {
        return service.search(CommentSearchCriteria.of(query, status), PageRequest.of(page, size, sort, direction));
    }

    @GetMapping("/statistics")
    public CommentStatistics statistics() {
        return service.statistics();
    }

    @GetMapping("/{id}")
    public CommentResponse get(@PathVariable("id") Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse create(@RequestBody CommentCreateRequest request) {
        return service.create(request);
    }

    @PatchMapping("/{id}")
    public CommentResponse update(@PathVariable("id") Long id, @RequestBody CommentUpdateRequest request) {
        return service.update(id, request);
    }

    @PutMapping("/{id}/status")
    public CommentResponse changeStatus(@PathVariable("id") Long id, @RequestBody StatusChangeRequest request) {
        return service.changeStatus(id, CommentStatus.parse(request.status()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        service.delete(id);
    }

}
