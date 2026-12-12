USE [RoomifyDB];
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

-- Đảm bảo không có Transaction đang mở.
IF @@TRANCOUNT <> 0
    THROW 52001, N'Đang có Transaction mở.', 1;

BEGIN TRY

    BEGIN TRANSACTION;

    -- Bổ sung cột phiên bản bảo mật.
    IF COL_LENGTH(N'dbo.Users', N'SecurityVersion') IS NULL
    BEGIN

        ALTER TABLE dbo.Users
        ADD SecurityVersion INT NOT NULL
            CONSTRAINT DF_Users_SecurityVersion
            DEFAULT (1);

        PRINT N'APPLIED: Đã tạo cột SecurityVersion.';

    END
    ELSE
    BEGIN

        PRINT N'SKIPPED: Cột SecurityVersion đã tồn tại.';

    END;

    -- Bổ sung CHECK Constraint sau khi cột đã tồn tại.
    IF NOT EXISTS
    (
        SELECT 1
        FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.Users')
            AND name = N'CK_Users_SecurityVersion'
    )
    BEGIN

        EXEC(N'
            ALTER TABLE dbo.Users
            WITH CHECK ADD CONSTRAINT CK_Users_SecurityVersion
            CHECK (SecurityVersion >= 1);
        ');

        PRINT N'APPLIED: Đã tạo CHECK Constraint.';

    END
    ELSE
    BEGIN

        PRINT N'SKIPPED: CHECK Constraint đã tồn tại.';

    END;

    COMMIT TRANSACTION;

    PRINT N'SUCCESS: Migration hoàn thành.';

END TRY
BEGIN CATCH

    IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;

    THROW;

END CATCH;
GO

-- Kiểm tra phiên bản bảo mật của tài khoản.
SELECT
    SecurityVersion,
    COUNT_BIG(*) AS TotalUsers
FROM dbo.Users
GROUP BY SecurityVersion;

-- Kiểm tra cấu trúc cột mới.
SELECT
    c.name AS ColumnName,
    TYPE_NAME(c.user_type_id) AS DataType,
    c.is_nullable AS IsNullable,
    dc.definition AS DefaultValue
FROM sys.columns AS c
LEFT JOIN sys.default_constraints AS dc
    ON dc.object_id = c.default_object_id
WHERE c.object_id = OBJECT_ID(N'dbo.Users')
    AND c.name = N'SecurityVersion';

-- Kiểm tra số lượng bảng và Transaction.
SELECT
    COUNT(*) AS TotalTables,
    @@TRANCOUNT AS OpenTransactions
FROM sys.tables
WHERE is_ms_shipped = 0;