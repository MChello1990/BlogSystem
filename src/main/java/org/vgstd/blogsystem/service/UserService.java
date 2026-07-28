package org.vgstd.blogsystem.service;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vgstd.blogsystem.common.PageQuery;
import org.vgstd.blogsystem.entity.User;
import org.vgstd.blogsystem.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.*;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public User register(User user) {
        if (userRepository.existsByUsername(user.getUsername())) {
            return null;
        }
        user.setRole("USER");
        user.setStatus("ACTIVE");
        if (user.getNickname() == null || user.getNickname().isEmpty()) {
            user.setNickname(user.getUsername());
        }
        User saved = userRepository.save(user);
        saved.setPassword(null);
        return saved;
    }

    public User login(String username, String password) {
        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isPresent() && userOpt.get().getPassword().equals(password)
                && "ACTIVE".equals(userOpt.get().getStatus())) {
            User user = userOpt.get();
            user.setPassword(null);
            return user;
        }
        return null;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPage(PageQuery req) {
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (req.getKeyword() != null && !req.getKeyword().isEmpty()) {
                String kw = "%" + req.getKeyword() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("username"), kw),
                        cb.like(root.get("nickname"), kw),
                        cb.like(root.get("email"), kw)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Pageable pageable = PageRequest.of(req.getPage() - 1, req.getSize(), Sort.by(Sort.Direction.DESC, "createTime"));
        Page<User> page = userRepository.findAll(spec, pageable);
        Map<String, Object> result = new HashMap<>();
        result.put("list", page.getContent());
        result.put("total", page.getTotalElements());
        return result;
    }

    public User getById(Long id) {
        return userRepository.findById(id).orElse(null);
    }

    @Transactional
    public User save(User user) {
        return userRepository.save(user);
    }

    @Transactional
    public User update(User user) {
        User existing = userRepository.findById(user.getId()).orElse(null);
        if (existing == null) return null;
        existing.setNickname(user.getNickname());
        existing.setEmail(user.getEmail());
        existing.setRole(user.getRole());
        existing.setStatus(user.getStatus());
        existing.setAvatar(user.getAvatar());
        if (user.getPassword() != null && !user.getPassword().isEmpty()) {
            existing.setPassword(user.getPassword());
        }
        return userRepository.save(existing);
    }

    @Transactional
    public void updateStatus(Long id, String status) {
        userRepository.findById(id).ifPresent(user -> {
            user.setStatus(status);
            userRepository.save(user);
        });
    }

    @Transactional
    public void delete(Long id) {
        userRepository.deleteById(id);
    }

    /**
     * 批量更新状态（事务保护）
     */
    @Transactional
    public void batchUpdateStatus(List<Long> ids, String status) {
        for (Long id : ids) {
            updateStatus(id, status);
        }
    }

    /**
     * 批量删除（事务保护）
     */
    @Transactional
    public void batchDelete(List<Long> ids) {
        for (Long id : ids) {
            userRepository.deleteById(id);
        }
    }

    public List<User> getAll() {
        return userRepository.findAll();
    }
}
