-- ============================================================
-- ROOMIFY - REFRESH TOKEN FAMILY V.02
-- Giai đoạn 06.4.3.4.2 - Session Security
-- Yêu cầu sao lưu Database trước khi thực thi.
-- ============================================================

USE [RoomifyDB];
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

-- Không chạy bên trong Transaction khác.
IF @@TRANCOUNT <> 0
    THROW 52060, N'Đang có Transaction mở.', 1;

BEGIN TRY

    -- ==================================================
    -- 01. KIỂM TRA DATABASE
    -- ==================================================

    IF DB_NAME() <> N'RoomifyDB'
        THROW 52061, N'Database không hợp lệ.', 1;

    IF OBJECT_ID(N'dbo.RefreshTokens', N'U') IS NULL
        THROW 52062, N'Không tìm thấy bảng RefreshTokens.', 1;

    IF COL_LENGTH(N'dbo.Users', N'SecurityVersion') IS NULL
        THROW 52063, N'Chưa triển khai SecurityVersion.', 1;

    BEGIN TRANSACTION;

    -- ==================================================
    -- 02. BỔ SUNG SESSION ID
    -- ==================================================

    IF COL_LENGTH(
        N'dbo.RefreshTokens',
        N'SessionId'
    ) IS NULL
    BEGIN

        ALTER TABLE dbo.RefreshTokens
        ADD SessionId UNIQUEIDENTIFIER NULL;

        -- Token cũ không xác định được phiên ban đầu.
        -- Gán SessionId riêng và thu hồi Token cũ.
        EXEC(N'
            UPDATE dbo.RefreshTokens
            SET
                SessionId = NEWID(),
                RevokedAt = COALESCE(
                    RevokedAt,
                    SYSUTCDATETIME()
                )
            WHERE SessionId IS NULL;
        ');

        EXEC(N'
            ALTER TABLE dbo.RefreshTokens
            ALTER COLUMN SessionId
                UNIQUEIDENTIFIER NOT NULL;
        ');

        PRINT N'APPLIED: Đã tạo SessionId.';

    END
    ELSE
    BEGIN

        PRINT N'SKIPPED: SessionId đã tồn tại.';

    END;

    -- ==================================================
    -- 03. KIỂM TRA CẤU TRÚC SESSION ID
    -- ==================================================

    IF NOT EXISTS
    (
        SELECT 1
        FROM sys.columns
        WHERE object_id =
            OBJECT_ID(N'dbo.RefreshTokens')
          AND name = N'SessionId'
          AND system_type_id =
            TYPE_ID(N'uniqueidentifier')
          AND is_nullable = 0
    )
    BEGIN

        THROW 52064,
            N'Cấu trúc SessionId không hợp lệ.',
            1;

    END;

    -- ==================================================
    -- 04. RÀNG BUỘC SESSION ID KHÔNG RỖNG
    -- ==================================================

    IF NOT EXISTS
    (
        SELECT 1
        FROM sys.check_constraints
        WHERE parent_object_id =
            OBJECT_ID(N'dbo.RefreshTokens')
          AND name =
            N'CK_RefreshTokens_SessionId'
    )
    BEGIN

        EXEC(N'
            ALTER TABLE dbo.RefreshTokens
            WITH CHECK ADD CONSTRAINT
                CK_RefreshTokens_SessionId
            CHECK
            (
                SessionId <>
                ''00000000-0000-0000-0000-000000000000''
            );
        ');

        PRINT N'APPLIED: Đã tạo CHECK Constraint.';

    END;

    -- ==================================================
    -- 05. INDEX HỖ TRỢ QUẢN LÝ PHIÊN
    -- ==================================================

    IF NOT EXISTS
    (
        SELECT 1
        FROM sys.indexes
        WHERE object_id =
            OBJECT_ID(N'dbo.RefreshTokens')
          AND name =
            N'IX_RefreshTokens_UserID_SessionId'
    )
    BEGIN

        EXEC(N'
            CREATE NONCLUSTERED INDEX
                IX_RefreshTokens_UserID_SessionId
            ON dbo.RefreshTokens
            (
                UserID,
                SessionId
            )
            INCLUDE (RevokedAt);
        ');

        PRINT N'APPLIED: Đã tạo Session Index.';

    END;

    -- ==================================================
    -- 06. HOÀN TẤT MIGRATION
    -- ==================================================

    COMMIT TRANSACTION;

    PRINT N'SUCCESS: Refresh Token Family V.02.';

END TRY
BEGIN CATCH

    IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;

    THROW;

END CATCH;
GO

-- ============================================================
-- 07. KIỂM TRA KẾT QUẢ MIGRATION
-- ============================================================

SELECT
    COLUMN_NAME,
    DATA_TYPE,
    IS_NULLABLE
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = 'dbo'
  AND TABLE_NAME = 'RefreshTokens'
  AND COLUMN_NAME = 'SessionId';

SELECT
    name AS ConstraintName,
    is_disabled AS IsDisabled,
    is_not_trusted AS IsNotTrusted
FROM sys.check_constraints
WHERE parent_object_id =
    OBJECT_ID(N'dbo.RefreshTokens')
  AND name = N'CK_RefreshTokens_SessionId';

SELECT
    name AS IndexName,
    type_desc AS IndexType,
    is_disabled AS IsDisabled
FROM sys.indexes
WHERE object_id =
    OBJECT_ID(N'dbo.RefreshTokens')
  AND name =
    N'IX_RefreshTokens_UserID_SessionId';

SELECT
    COUNT_BIG(*) AS TotalRefreshTokens,

    COUNT_BIG(
        CASE WHEN RevokedAt IS NOT NULL THEN 1 END
    ) AS RevokedTokens,

    COUNT_BIG(
        CASE
            WHEN RevokedAt IS NULL
             AND ExpiresAt > SYSUTCDATETIME()
            THEN 1
        END
    ) AS ActiveTokens,

    COUNT_BIG(DISTINCT SessionId) AS TotalSessions

FROM dbo.RefreshTokens;

SELECT COUNT(*) AS TotalTables
FROM sys.tables
WHERE is_ms_shipped = 0;

SELECT @@TRANCOUNT AS OpenTransactions;
GO