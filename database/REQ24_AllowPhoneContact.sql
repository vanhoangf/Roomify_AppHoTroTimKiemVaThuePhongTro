-- Roomify: migration bổ sung quyền chia sẻ số điện thoại.
-- Chạy trên database hiện có, không chạy lại script tạo database.
USE [RoomifyDB];
GO
SET XACT_ABORT ON;
SET NOCOUNT ON;
BEGIN TRY
    BEGIN TRANSACTION;

    IF OBJECT_ID(N'dbo.LandlordProfiles', N'U') IS NULL
        THROW 52024, N'Không tìm thấy bảng LandlordProfiles.', 1;

    IF COL_LENGTH(N'dbo.LandlordProfiles', N'AllowPhoneContact') IS NULL
    BEGIN
        ALTER TABLE dbo.LandlordProfiles
            ADD AllowPhoneContact BIT NOT NULL
                CONSTRAINT DF_LandlordProfiles_AllowPhoneContact DEFAULT (0);
    END;

    IF NOT EXISTS (
        SELECT 1 FROM sys.columns
        WHERE object_id = OBJECT_ID(N'dbo.LandlordProfiles')
          AND name = N'AllowPhoneContact'
          AND system_type_id = TYPE_ID(N'bit')
          AND is_nullable = 0
    )
        THROW 52025, N'Cột AllowPhoneContact không đúng kiểu BIT NOT NULL.', 1;

    -- Không thay đổi quyền của các chủ trọ khi chạy lại migration.
    COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO
SELECT COUNT_BIG(*) AS TotalLandlords,
       COUNT_BIG(CASE WHEN AllowPhoneContact = 1 THEN 1 END) AS AllowedLandlords
FROM dbo.LandlordProfiles;
GO
