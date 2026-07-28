package org.vgstd.blogsystem.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "bs_operation_log")
public class OperationLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100)
    private String module;

    @Column(length = 50)
    private String action;

    @Column(length = 500)
    private String description;

    @Column(name = "operator_id")
    private Long operatorId;

    @Column(length = 50)
    private String operatorName;

    @Column(length = 50)
    private String ip;

    @Column(name = "request_method", length = 10)
    private String requestMethod;

    @Column(length = 500)
    private String requestUrl;

    @Column(name = "method_name", length = 200)
    private String methodName;

    @Column(name = "execution_time")
    private Long executionTime;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(length = 20)
    private String status = "SUCCESS"; // SUCCESS, FAIL

    @Column(name = "create_time")
    private LocalDateTime createTime = LocalDateTime.now();
}
