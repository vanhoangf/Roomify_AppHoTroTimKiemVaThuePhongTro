USE [RoomifyDB];
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRY

    BEGIN TRANSACTION;

    -- ==================================================
    -- 1. TRẠNG THÁI BẮT BUỘC ĐỔI MẬT KHẨU
    -- ==================================================

    IF COL_LENGTH('dbo.Users', 'MustChangePassword') IS NULL
    BEGIN
        ALTER TABLE dbo.Users
        ADD MustChangePassword BIT NOT NULL
            CONSTRAINT DF_Users_MustChangePassword
            DEFAULT (0);
    END;

    -- ==================================================
    -- 2. THỜI HẠN MẬT KHẨU TẠM THỜI
    -- ==================================================

    IF COL_LENGTH(
        'dbo.Users',
        'TemporaryPasswordExpiresAt'
    ) IS NULL
    BEGIN
        ALTER TABLE dbo.Users
        ADD TemporaryPasswordExpiresAt DATETIME2(7) NULL;
    END;

    -- ==================================================
    -- 3. THỜI ĐIỂM ADMIN CẤP LẠI MẬT KHẨU
    -- ==================================================

    IF COL_LENGTH('dbo.Users', 'PasswordResetAt') IS NULL
    BEGIN
        ALTER TABLE dbo.Users
        ADD PasswordResetAt DATETIME2(7) NULL;
    END;

    -- ==================================================
    -- 4. ADMIN THỰC HIỆN CẤP LẠI MẬT KHẨU
    -- ==================================================

    IF COL_LENGTH(
        'dbo.Users',
        'PasswordResetByUserId'
    ) IS NULL
    BEGIN
        ALTER TABLE dbo.Users
        ADD PasswordResetByUserId BIGINT NULL;
    END;

    -- ==================================================
    -- 5. RÀNG BUỘC KHÓA NGOẠI
    -- ==================================================

    IF NOT EXISTS (
        SELECT 1
        FROM sys.foreign_keys
        WHERE name = 'FK_Users_PasswordResetByUser'
          AND parent_object_id = OBJECT_ID('dbo.Users')
    )
    BEGIN
        EXEC(N'
            ALTER TABLE dbo.Users
            WITH CHECK ADD CONSTRAINT
                FK_Users_PasswordResetByUser
            FOREIGN KEY (PasswordResetByUserId)
            REFERENCES dbo.Users(UserId);
        ');
    END;

    -- ==================================================
    -- 6. RÀNG BUỘC TRẠNG THÁI MẬT KHẨU TẠM
    -- ==================================================

    IF NOT EXISTS (
        SELECT 1
        FROM sys.check_constraints
        WHERE name = 'CK_Users_TemporaryPassword'
          AND parent_object_id = OBJECT_ID('dbo.Users')
    )
    BEGIN
        EXEC(N'
            ALTER TABLE dbo.Users
            WITH CHECK ADD CONSTRAINT
                CK_Users_TemporaryPassword
            CHECK (
                (
                    MustChangePassword = 0
                    AND TemporaryPasswordExpiresAt IS NULL
                )
                OR
                (
                    MustChangePassword = 1
                    AND TemporaryPasswordExpiresAt IS NOT NULL
                    AND PasswordResetAt IS NOT NULL
                    AND PasswordResetByUserId IS NOT NULL
                    AND TemporaryPasswordExpiresAt > PasswordResetAt
                )
            );
        ');
    END;

    -- ==================================================
    -- 7. KIỂM TRA THÔNG TIN RESET
    -- ==================================================

    IF NOT EXISTS (
        SELECT 1
        FROM sys.check_constraints
        WHERE name = 'CK_Users_PasswordResetMetadata'
          AND parent_object_id = OBJECT_ID('dbo.Users')
    )
    BEGIN
        EXEC(N'
            ALTER TABLE dbo.Users
            WITH CHECK ADD CONSTRAINT
                CK_Users_PasswordResetMetadata
            CHECK (
                (
                    PasswordResetAt IS NULL
                    AND PasswordResetByUserId IS NULL
                )
                OR
                (
                    PasswordResetAt IS NOT NULL
                    AND PasswordResetByUserId IS NOT NULL
                )
            );
        ');
    END;

    COMMIT TRANSACTION;

    PRINT N'Migration Admin Password Recovery thành công.';

END TRY
BEGIN CATCH

    IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;

    THROW;

END CATCH;
GO

-- ==================================================
-- 8. KIỂM TRA KẾT QUẢ MIGRATION
-- ==================================================

SELECT
    UserId,
    Email,
    SecurityVersion,
    MustChangePassword,
    TemporaryPasswordExpiresAt,
    PasswordResetAt,
    PasswordResetByUserId
FROM dbo.Users
ORDER BY UserId;

-- Kiểm tra cấu trúc các cột mới.
SELECT
    COLUMN_NAME,
    DATA_TYPE,
    IS_NULLABLE,
    COLUMN_DEFAULT
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = 'dbo'
  AND TABLE_NAME = 'Users'
  AND COLUMN_NAME IN (
      'MustChangePassword',
      'TemporaryPasswordExpiresAt',
      'PasswordResetAt',
      'PasswordResetByUserId'
  );

-- Kiểm tra các ràng buộc mới.
SELECT
    name AS ConstraintName,
    type_desc AS ConstraintType
FROM sys.objects
WHERE parent_object_id = OBJECT_ID('dbo.Users')
  AND name IN (
      'DF_Users_MustChangePassword',
      'FK_Users_PasswordResetByUser',
      'CK_Users_TemporaryPassword',
      'CK_Users_PasswordResetMetadata'
  );

-- Kiểm tra số lượng bảng.
SELECT COUNT(*) AS TotalTables
FROM sys.tables
WHERE is_ms_shipped = 0;

-- Kiểm tra Transaction còn mở.
SELECT @@TRANCOUNT AS OpenTransactions;
GO