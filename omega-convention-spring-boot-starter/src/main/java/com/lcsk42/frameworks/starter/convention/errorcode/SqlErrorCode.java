package com.lcsk42.frameworks.starter.convention.errorcode;

import com.lcsk42.frameworks.starter.convention.enums.BusinessDomainEnum;
import com.lcsk42.frameworks.starter.convention.enums.ErrorSourceEnum;
import com.lcsk42.frameworks.starter.convention.model.ErrorNumber;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SqlErrorCode implements ErrorCode {


    RECORD_NOT_FOUND(
            ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(1),
            "error.sql.record-not-found"),
    RECORD_ALREADY_EXISTS(
            ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(2),
            "error.sql.record-already-exists"),
    DUPLICATE_KEY(
            ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(3),
            "error.sql.duplicate-key"),
    DATA_INTEGRITY_VIOLATION(
            ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(4),
            "error.sql.data-integrity-violation"),
    FOREIGN_KEY_VIOLATION(
            ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(5),
            "error.sql.foreign-key-violation"),
    UNIQUE_CONSTRAINT_VIOLATION(
            ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(6),
            "error.sql.unique-constraint-violation"),
    NOT_NULL_CONSTRAINT_VIOLATION(
            ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(7),
            "error.sql.not-null-constraint-violation"),
    CHECK_CONSTRAINT_VIOLATION(
            ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(8),
            "error.sql.check-constraint-violation"),
    COLUMN_OUT_OF_RANGE(
            ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(9),
            "error.sql.column-out-of-range"),
    DATA_TYPE_MISMATCH(
            ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(10),
            "error.sql.data-type-mismatch"),
    INVALID_SQL_PARAMETER(
            ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(11),
            "error.sql.invalid-sql-parameter"),
    INVALID_PAGINATION_PARAMETER(
            ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(12),
            "error.sql.invalid-pagination-parameter"),
    OPTIMISTIC_LOCK_CONFLICT(
            ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(13),
            "error.sql.optimistic-lock-conflict"),
    PESSIMISTIC_LOCK_CONFLICT(
            ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(14),
            "error.sql.pessimistic-lock-conflict"),
    RECORD_VERSION_MISMATCH(
            ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(15),
            "error.sql.record-version-mismatch"),

    SQL_EXECUTION_FAILED(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(1),
            "error.sql.sql-execution-failed"),
    SQL_SYNTAX_ERROR(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(2),
            "error.sql.sql-syntax-error"),
    SQL_QUERY_TIMEOUT(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(3),
            "error.sql.sql-query-timeout"),
    SQL_UPDATE_TIMEOUT(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(4),
            "error.sql.sql-update-timeout"),
    SQL_DEADLOCK(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(5),
            "error.sql.sql-deadlock"),
    SQL_LOCK_TIMEOUT(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(6),
            "error.sql.sql-lock-timeout"),
    TRANSACTION_ROLLBACK(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(7),
            "error.sql.transaction-rollback"),
    TRANSACTION_COMMIT_FAILED(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(8),
            "error.sql.transaction-commit-failed"),
    TRANSACTION_BEGIN_FAILED(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(9),
            "error.sql.transaction-begin-failed"),
    TRANSACTION_NESTED_NOT_SUPPORTED(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(10),
            "error.sql.transaction-nested-not-supported"),
    DATABASE_CONNECTION_FAILED(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(11),
            "error.sql.database-connection-failed"),
    DATABASE_CONNECTION_TIMEOUT(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(12),
            "error.sql.database-connection-timeout"),
    DATABASE_CONNECTION_POOL_EXHAUSTED(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(13),
            "error.sql.database-connection-pool-exhausted"),
    DATABASE_UNAVAILABLE(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(14),
            "error.sql.database-unavailable"),
    DATABASE_DISK_FULL(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(15),
            "error.sql.database-disk-full"),
    DATABASE_TABLE_NOT_FOUND(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(16),
            "error.sql.database-table-not-found"),
    DATABASE_COLUMN_NOT_FOUND(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(17),
            "error.sql.database-column-not-found"),
    DATABASE_INDEX_MISSING(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(18),
            "error.sql.database-index-missing"),
    DATABASE_PERMISSION_DENIED(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(19),
            "error.sql.database-permission-denied"),
    DATABASE_MIGRATION_FAILED(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(20),
            "error.sql.database-migration-failed"),
    DATABASE_MAPPING_FAILED(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(21),
            "error.sql.database-mapping-failed"),
    DATABASE_UNKNOWN_EXCEPTION(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(22),
            "error.sql.database-unknown-exception"),

    REMOTE_DATABASE_UNREACHABLE(
            ErrorSourceEnum.REMOTE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(1),
            "error.sql.remote-database-unreachable"),
    REMOTE_DATABASE_TIMEOUT(
            ErrorSourceEnum.REMOTE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(2),
            "error.sql.remote-database-timeout"),
    REMOTE_REPLICATION_LAG(
            ErrorSourceEnum.REMOTE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(3),
            "error.sql.remote-replication-lag"),
    REMOTE_REPLICATION_FAILED(
            ErrorSourceEnum.REMOTE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(4),
            "error.sql.remote-replication-failed"),
    REMOTE_READ_ONLY(
            ErrorSourceEnum.REMOTE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(5),
            "error.sql.remote-read-only"),
    REMOTE_FAILOVER_IN_PROGRESS(
            ErrorSourceEnum.REMOTE,
            BusinessDomainEnum.SQL,
            ErrorNumber.of(6),
            "error.sql.remote-failover-in-progress"),

    ;

    /**
     * 错误来源（客户端/服务端/远程）。
     */
    private final ErrorSourceEnum errorSourceEnum;

    /**
     * 错误发生的业务域。
     */
    private final BusinessDomainEnum businessDomainEnum;

    /**
     * 业务域内的唯一错误编号。
     */
    private final ErrorNumber errorNumber;

    /**
     * 国际化消息 Key，对应 messages*.properties 中的文案键。
     */
    private final String messageKey;
}
