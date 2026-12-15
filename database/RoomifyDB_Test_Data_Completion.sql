-- ============================================================================
-- ROOMIFYDB_TEST_DATA_COMPLETION.SQL | SQL SERVER 2022 / RoomifyDB
-- Source baseline: RoomifyDB_Final_Setup(1).sql supplied by the project owner.
-- Purpose: ADDITIVE, IDEMPOTENT QA fixtures + scoped repairs of known demo history.
-- NO DROP / NO TRUNCATE / NO DELETE / NO DISABLE CHECKS / NO PASSWORD RESET.
-- Run ONLY against a backed-up RoomifyDB used for development / QA.
-- ============================================================================
-- IMPORTANT PRIVACY AND DATA ORIGIN
-- * The seven original user-supplied accounts and their credentials are KEPT.
-- * New [QA] records are SYNTHETIC test fixtures, NOT verified real identities,
--   addresses, university affiliation, rentals, receipts or bank transactions.
-- * A Cloudinary asset is inserted only when its URL was provided by the user.
--   No invented image link, CCCD image, transaction proof or contract PDF.
-- * The existing 28-table schema is never altered.
-- * Reset/email/device/refresh tokens must be created by the running app.
-- * Rerunning this file does not duplicate records with stable QA identifiers.
--
-- COVERAGE SUMMARY
-- Login: active, locked, unverified email, verified/unverified profiles.
-- Rooms: search, male/female/all, active/inactive properties, draft/pending/
--        rejected/hidden/published; available/reserved/rented (seed baseline).
-- Appointments: pending/proposed/confirmed/completed/rejected/cancelled + history.
-- Rental requests: pending/approved/rejected/cancelled, contract pending/completed.
-- Payment: PAID/PENDING/FAILED/CANCELLED, DEPOSIT/RENT/UTILITY/OTHER.
-- Messages: conversations and read/unread messages; notifications; reports;
-- Reviews: VISIBLE (baseline) and HIDDEN (new QA); statistics; saves/views.
-- Extra media upload and negative/security API tests still REQUIRE app execution.
-- ============================================================================
SET NOCOUNT ON;
SET XACT_ABORT ON;
GO
IF DB_ID(N'RoomifyDB') IS NULL
    THROW 51000, N'RoomifyDB does not exist. Run the Final Setup on a test server first.', 1;
GO
USE [RoomifyDB];
GO
IF DB_NAME() <> N'RoomifyDB'
    THROW 51001, N'Incorrect database selected. Aborting QA completion.', 1;
GO

-- Options: safe defaults. You can turn either off before the first execution.
DECLARE @RepairKnownSeedChronology bit = 1; -- only known demo records with impossible dates
DECLARE @AttachKnownStudent03Card bit = 1; -- only provided, user-owned Cloudinary URL
DECLARE @AssignUniversityFromStudentCards bit = 1; -- fills NULL only; verify provided student-card school

BEGIN TRY
    BEGIN TRANSACTION;

    -- 0. Strong preflight: this MUST be the schema and base accounts in the input.
    IF OBJECT_ID(N'dbo.Users',N'U') IS NULL OR OBJECT_ID(N'dbo.Rooms',N'U') IS NULL
       OR OBJECT_ID(N'dbo.ViewingAppointmentHistories',N'U') IS NULL
       OR OBJECT_ID(N'dbo.PasswordResetTokens',N'U') IS NULL
       OR OBJECT_ID(N'dbo.StudentProfiles',N'U') IS NULL
       OR COL_LENGTH('dbo.Users','SecurityVersion') IS NULL
       OR COL_LENGTH('dbo.LandlordProfiles','AllowPhoneContact') IS NULL
       OR COL_LENGTH('dbo.PasswordResetTokens','RequestedByUserID') IS NULL
       THROW 51002, N'Schema does not match the RoomifyDB reference; no writes performed.', 1;

    DECLARE @Now datetime2(7) = SYSUTCDATETIME();
    DECLARE @AdminUserID bigint, @Student1UserID bigint, @Student2UserID bigint,
            @Student3UserID bigint, @Landlord1UserID bigint, @Landlord2UserID bigint;
    DECLARE @Student1ID bigint, @Student2ID bigint, @Student3ID bigint,
            @Landlord1ID bigint, @Landlord2ID bigint;
    DECLARE @RoleStudent int, @RoleLandlord int, @UniversityID bigint,
            @ProvinceID int, @WardID int, @PropertyTypeID int;

    SELECT @RoleStudent=RoleID FROM dbo.Roles WHERE RoleCode='STUDENT';
    SELECT @RoleLandlord=RoleID FROM dbo.Roles WHERE RoleCode='LANDLORD';
    SELECT @AdminUserID=UserID FROM dbo.Users WHERE Email='hovanhoang959@gmail.com';
    SELECT @Student1UserID=UserID FROM dbo.Users WHERE Email='vanhoang251806@gmail.com';
    SELECT @Student2UserID=UserID FROM dbo.Users WHERE Email='hoangnhat250606@gmail.com';
    SELECT @Student3UserID=UserID FROM dbo.Users WHERE Email='quang21042006@gmail.com';
    SELECT @Landlord1UserID=UserID FROM dbo.Users WHERE Email='vanhoangcoder@gmail.com';
    SELECT @Landlord2UserID=UserID FROM dbo.Users WHERE Email='hoangnhat250607@gmail.com';
    SELECT @Student1ID=StudentID FROM dbo.StudentProfiles WHERE UserID=@Student1UserID;
    SELECT @Student2ID=StudentID FROM dbo.StudentProfiles WHERE UserID=@Student2UserID;
    SELECT @Student3ID=StudentID FROM dbo.StudentProfiles WHERE UserID=@Student3UserID;
    SELECT @Landlord1ID=LandlordID FROM dbo.LandlordProfiles WHERE UserID=@Landlord1UserID;
    SELECT @Landlord2ID=LandlordID FROM dbo.LandlordProfiles WHERE UserID=@Landlord2UserID;
    SELECT TOP (1) @UniversityID=UniversityID FROM dbo.Universities
      WHERE UniversityName=N'Trường Đại học Sư phạm Kỹ thuật - Đại học Đà Nẵng';
    SELECT TOP (1) @ProvinceID=ProvinceID FROM dbo.Provinces WHERE ProvinceName=N'Thành phố Đà Nẵng';
    SELECT TOP (1) @WardID=WardID FROM dbo.Wards
      WHERE ProvinceID=@ProvinceID AND WardName=N'Phường Hòa Khánh';
    SELECT TOP (1) @PropertyTypeID=PropertyTypeID FROM dbo.PropertyTypes WHERE TypeName=N'Nhà trọ';

    IF @RoleStudent IS NULL OR @RoleLandlord IS NULL OR @AdminUserID IS NULL
       OR @Student1ID IS NULL OR @Student2ID IS NULL OR @Student3ID IS NULL
       OR @Landlord1ID IS NULL OR @Landlord2ID IS NULL
       OR @UniversityID IS NULL OR @ProvinceID IS NULL OR @WardID IS NULL
       OR @PropertyTypeID IS NULL
       THROW 51003, N'Required baseline records are missing; do not create orphan fixtures.', 1;
    IF NOT EXISTS (SELECT 1 FROM dbo.Users u JOIN dbo.Roles r ON r.RoleID=u.RoleID
                   WHERE u.UserID=@AdminUserID AND r.RoleCode='ADMIN')
       THROW 51004, N'Baseline Admin account role mismatch.', 1;

    -- 1. Optional real Cloudinary URL shared explicitly for StudentCode 2337.
    --    A document URL is not proof of verified status; never flip IsVerified.
    IF @AttachKnownStudent03Card=1
       UPDATE dbo.StudentProfiles
          SET StudentCardURL=N'https://res.cloudinary.com/vpbekfo1/image/upload/v1797262782/student03-card.png',
              UpdatedAt=@Now
        WHERE StudentCode='2415053122337' AND StudentCardURL IS NULL;

    --    Link the university shown on user-provided UTE student cards; NULL only.
    --    Set @AssignUniversityFromStudentCards=0 if any profile is not UTE.
    IF @AssignUniversityFromStudentCards=1
       UPDATE dbo.StudentProfiles
          SET UniversityID=@UniversityID, UpdatedAt=@Now
        WHERE StudentCode IN ('2415053122319','2415053122332','2415053122337')
          AND UniversityID IS NULL;

    -- 2. Three explicitly synthetic login / access-control fixtures.
    --    Known QA password: Roomify@123; unique PBKDF2/IdentityV3 salt per account.
    --    Reserved .invalid addresses are non-deliverable: NEVER send SMTP there.
    IF NOT EXISTS(SELECT 1 FROM dbo.Users WHERE Email='qa.student.locked@roomify.invalid')
       INSERT dbo.Users(RoleID, Email, PasswordHash, FullName, Phone, AvatarURL,
           Status, EmailVerified, LockedReason, LockedAt, LockedByUserID,
           LastLoginAt, CreatedAt, UpdatedAt, SecurityVersion, MustChangePassword,
           TemporaryPasswordExpiresAt, PasswordResetAt, PasswordResetByUserId)
       VALUES(@RoleStudent,'qa.student.locked@roomify.invalid','AQAAAAIAAYagAAAAEDfDfSlm2mTOVCPo4UAL/9U3+PborKjglnssZPPcvSMyoPxawuwRlgZAJlg8lotYdA==',
           N'[QA] Sinh viên bị khóa',NULL,NULL,'LOCKED',1,
           N'[QA] Tình huống khóa tài khoản thử nghiệm',DATEADD(DAY,-1,@Now),@AdminUserID,
           NULL,DATEADD(DAY,-80,@Now),@Now,1,0,NULL,NULL,NULL);
    IF NOT EXISTS(SELECT 1 FROM dbo.Users WHERE Email='qa.student.unverified@roomify.invalid')
       INSERT dbo.Users(RoleID, Email, PasswordHash, FullName, Phone, AvatarURL,
           Status, EmailVerified, LockedReason, LockedAt, LockedByUserID,
           LastLoginAt, CreatedAt, UpdatedAt, SecurityVersion, MustChangePassword,
           TemporaryPasswordExpiresAt, PasswordResetAt, PasswordResetByUserId)
       VALUES(@RoleStudent,'qa.student.unverified@roomify.invalid','AQAAAAIAAYagAAAAEA4/iTtA4d6dUHwtJQRcAtgpqpjos4ZWFuhHCEnSUtqnjTuxR02uarYbdrbo14cc4w==',
           N'[QA] Sinh viên chưa xác minh',NULL,NULL,'ACTIVE',0,NULL,NULL,NULL,
           NULL,DATEADD(DAY,-80,@Now),@Now,1,0,NULL,NULL,NULL);
    IF NOT EXISTS(SELECT 1 FROM dbo.Users WHERE Email='qa.landlord.unverified@roomify.invalid')
       INSERT dbo.Users(RoleID, Email, PasswordHash, FullName, Phone, AvatarURL,
           Status, EmailVerified, LockedReason, LockedAt, LockedByUserID,
           LastLoginAt, CreatedAt, UpdatedAt, SecurityVersion, MustChangePassword,
           TemporaryPasswordExpiresAt, PasswordResetAt, PasswordResetByUserId)
       VALUES(@RoleLandlord,'qa.landlord.unverified@roomify.invalid','AQAAAAIAAYagAAAAEB/QSFJNGF1w1GA3VYz5jmeFZ9w8+xT9RdKgiDPJREkPHBDDub/qlHEQsQ69xA1yww==',
           N'[QA] Chủ trọ chưa xác minh',NULL,NULL,'ACTIVE',0,NULL,NULL,NULL,
           NULL,DATEADD(DAY,-80,@Now),@Now,1,0,NULL,NULL,NULL);

    DECLARE @LockedUserID bigint=(SELECT UserID FROM dbo.Users WHERE Email='qa.student.locked@roomify.invalid');
    DECLARE @UnverifiedUserID bigint=(SELECT UserID FROM dbo.Users WHERE Email='qa.student.unverified@roomify.invalid');
    DECLARE @UnverifiedLandlordUserID bigint=(SELECT UserID FROM dbo.Users WHERE Email='qa.landlord.unverified@roomify.invalid');
    IF EXISTS(SELECT 1 FROM dbo.Users WHERE UserID IN (@LockedUserID,@UnverifiedUserID)
                  AND RoleID<>@RoleStudent)
       OR EXISTS(SELECT 1 FROM dbo.Users WHERE UserID=@UnverifiedLandlordUserID
                  AND RoleID<>@RoleLandlord)
       THROW 51005, N'Existing QA email is assigned to a different role.', 1;

    IF NOT EXISTS(SELECT 1 FROM dbo.StudentProfiles WHERE UserID=@LockedUserID)
       INSERT dbo.StudentProfiles(UserID,UniversityID,StudentCode,StudentCardURL,
                  IsVerified,VerifiedByUserID,VerifiedAt,CreatedAt,UpdatedAt)
       VALUES(@LockedUserID,@UniversityID,'QA-STUDENT-LOCK',NULL,0,NULL,NULL,DATEADD(DAY,-80,@Now),@Now);
    IF NOT EXISTS(SELECT 1 FROM dbo.StudentProfiles WHERE UserID=@UnverifiedUserID)
       INSERT dbo.StudentProfiles(UserID,UniversityID,StudentCode,StudentCardURL,
                  IsVerified,VerifiedByUserID,VerifiedAt,CreatedAt,UpdatedAt)
       VALUES(@UnverifiedUserID,@UniversityID,'QA-STUDENT-UNVERIFIED',NULL,0,NULL,NULL,DATEADD(DAY,-80,@Now),@Now);
    IF NOT EXISTS(SELECT 1 FROM dbo.LandlordProfiles WHERE UserID=@UnverifiedLandlordUserID)
       INSERT dbo.LandlordProfiles(UserID,IdentityNumber,IdentityDocumentURL,IsVerified,
            VerifiedByUserID,VerifiedAt,CreatedAt,UpdatedAt,AllowPhoneContact)
       VALUES(@UnverifiedLandlordUserID,NULL,NULL,0,NULL,NULL,DATEADD(DAY,-80,@Now),@Now,0);

    -- Inactive catalog fixtures for Admin filters and Reactivate flows.
    IF NOT EXISTS(SELECT 1 FROM dbo.PropertyTypes WHERE TypeName=N'[QA] Loại hình tạm ngừng')
       INSERT dbo.PropertyTypes(TypeName,IsActive) VALUES(N'[QA] Loại hình tạm ngừng',0);
    IF NOT EXISTS(SELECT 1 FROM dbo.Amenities WHERE AmenityName=N'[QA] Tiện ích tạm ngừng')
       INSERT dbo.Amenities(AmenityName,IconURL,IsActive) VALUES(N'[QA] Tiện ích tạm ngừng',NULL,0);
    IF NOT EXISTS(SELECT 1 FROM dbo.Universities WHERE UniversityName=N'[QA] Trường thử nghiệm tạm ngừng')
       INSERT dbo.Universities(UniversityName,ProvinceID,WardID,AddressLine,Latitude,Longitude,IsActive)
       VALUES(N'[QA] Trường thử nghiệm tạm ngừng',@ProvinceID,NULL,
              N'[QA] Không phải cơ sở đào tạo có thật',NULL,NULL,0);

    -- 3. QA properties: location coordinates/addresses are illustrative only.
    IF NOT EXISTS(SELECT 1 FROM dbo.Properties WHERE LandlordID=@Landlord1ID
                  AND PropertyName=N'[QA] Khu trọ thử nghiệm nghiệp vụ')
       INSERT dbo.Properties(LandlordID,PropertyTypeID,PropertyName,Description,
                 ProvinceID,WardID,AddressLine,Latitude,Longitude,Status,CreatedAt,UpdatedAt)
       VALUES(@Landlord1ID,@PropertyTypeID,N'[QA] Khu trọ thử nghiệm nghiệp vụ',
          N'Dữ liệu mô phỏng để kiểm tra chức năng; không phải địa chỉ cho thuê thật.',
          @ProvinceID,@WardID,N'[QA] Đường thử nghiệm (không phải địa chỉ thật)',
          NULL,NULL,'ACTIVE',DATEADD(DAY,-260,@Now),DATEADD(DAY,-2,@Now));
    IF NOT EXISTS(SELECT 1 FROM dbo.Properties WHERE LandlordID=@Landlord2ID
                  AND PropertyName=N'[QA] Khu trọ tạm ngừng hoạt động')
       INSERT dbo.Properties(LandlordID,PropertyTypeID,PropertyName,Description,
                 ProvinceID,WardID,AddressLine,Latitude,Longitude,Status,CreatedAt,UpdatedAt)
       VALUES(@Landlord2ID,@PropertyTypeID,N'[QA] Khu trọ tạm ngừng hoạt động',
          N'Fixture kiểm tra loại khu trọ không hiển thị công khai.',
          @ProvinceID,@WardID,N'[QA] Khu vực thử nghiệm (không phải địa chỉ thật)',
          NULL,NULL,'INACTIVE',DATEADD(DAY,-260,@Now),DATEADD(DAY,-2,@Now));

    DECLARE @QAProperty bigint=(SELECT TOP(1) PropertyID FROM dbo.Properties
       WHERE LandlordID=@Landlord1ID AND PropertyName=N'[QA] Khu trọ thử nghiệm nghiệp vụ' ORDER BY PropertyID);
    DECLARE @QAInactiveProperty bigint=(SELECT TOP(1) PropertyID FROM dbo.Properties
       WHERE LandlordID=@Landlord2ID AND PropertyName=N'[QA] Khu trọ tạm ngừng hoạt động' ORDER BY PropertyID);

    DECLARE @RoomCases TABLE(RoomNumber nvarchar(50) PRIMARY KEY, PropertyID bigint,
       Title nvarchar(255), ListingStatus varchar(30), AvailabilityStatus varchar(20),
       GenderPreference varchar(20), Price decimal(18,2), Area decimal(8,2), MaxPeople int);
    INSERT @RoomCases VALUES
       (N'QA-A01',@QAProperty,N'[QA] Phòng có thể đặt lịch và yêu cầu thuê','PUBLISHED','AVAILABLE','ALL',1800000,20,2),
       (N'QA-A02',@QAProperty,N'[QA] Phòng ưu tiên nữ - lọc tìm kiếm','PUBLISHED','AVAILABLE','FEMALE',1900000,21,2),
       (N'QA-A03',@QAProperty,N'[QA] Phòng ưu tiên nam - lọc tìm kiếm','PUBLISHED','AVAILABLE','MALE',2000000,22,2),
       (N'QA-A04',@QAProperty,N'[QA] Phòng bản nháp để gửi duyệt','DRAFT','AVAILABLE','ALL',2100000,23,2),
       (N'QA-A05',@QAProperty,N'[QA] Phòng đang chờ Admin duyệt','PENDING','AVAILABLE','ALL',2200000,24,2),
       (N'QA-A06',@QAProperty,N'[QA] Phòng đã bị từ chối để chỉnh sửa','REJECTED','AVAILABLE','ALL',2300000,25,2),
       (N'QA-A07',@QAProperty,N'[QA] Phòng chủ trọ đang ẩn tin','HIDDEN','AVAILABLE','ALL',2400000,26,2),
       (N'QA-A08',@QAProperty,N'[QA] Phòng đã kết thúc hợp đồng','PUBLISHED','AVAILABLE','ALL',2500000,27,2),
       (N'QA-A09',@QAProperty,N'[QA] Phòng có hợp đồng chờ sinh viên','PUBLISHED','AVAILABLE','ALL',2600000,28,2),
       (N'QA-A10',@QAProperty,N'[QA] Phòng có hợp đồng đã hủy','PUBLISHED','AVAILABLE','ALL',2700000,29,2),
       (N'QA-X01',@QAInactiveProperty,N'[QA] Phòng thuộc khu trọ tạm ngừng','PUBLISHED','AVAILABLE','ALL',1700000,18,2);

    INSERT dbo.Rooms(PropertyID,RoomNumber,Title,Description,AreaM2,RentPrice,DepositAmount,
          ElectricityPrice,WaterPrice,InternetPrice,ServiceFee,ParkingFee,MaxOccupants,
          GenderPreference,AvailableFrom,ListingStatus,AvailabilityStatus,ViewCount,
          ReviewedByUserID,ReviewedAt,RejectionReason,PublishedAt,CreatedAt,UpdatedAt)
    SELECT t.PropertyID,t.RoomNumber,t.Title,
       N'[QA] Dữ liệu mô phỏng; chưa tải ảnh. Không phải phòng đang cho thuê thật.',
       t.Area,t.Price,t.Price/2,3500,60000,100000,50000,50000,t.MaxPeople,
       t.GenderPreference,CONVERT(date,DATEADD(DAY,5,@Now)),t.ListingStatus,
       t.AvailabilityStatus,0,
       CASE WHEN t.ListingStatus IN ('PUBLISHED','REJECTED') THEN @AdminUserID END,
       CASE WHEN t.ListingStatus IN ('PUBLISHED','REJECTED') THEN DATEADD(DAY,-220,@Now) END,
       CASE WHEN t.ListingStatus='REJECTED' THEN N'[QA] Thử nghiệm nhập lý do từ chối' END,
       CASE WHEN t.ListingStatus='PUBLISHED' THEN DATEADD(DAY,-219,@Now) END,
       DATEADD(DAY,-240,@Now),DATEADD(DAY,-1,@Now)
    FROM @RoomCases t
    WHERE NOT EXISTS(SELECT 1 FROM dbo.Rooms r
                     WHERE r.PropertyID=t.PropertyID AND r.RoomNumber=t.RoomNumber);

    DECLARE @RoomA01 bigint=(SELECT RoomID FROM dbo.Rooms WHERE PropertyID=@QAProperty AND RoomNumber=N'QA-A01');
    DECLARE @RoomA02 bigint=(SELECT RoomID FROM dbo.Rooms WHERE PropertyID=@QAProperty AND RoomNumber=N'QA-A02');
    DECLARE @RoomA03 bigint=(SELECT RoomID FROM dbo.Rooms WHERE PropertyID=@QAProperty AND RoomNumber=N'QA-A03');
    DECLARE @RoomA08 bigint=(SELECT RoomID FROM dbo.Rooms WHERE PropertyID=@QAProperty AND RoomNumber=N'QA-A08');
    DECLARE @RoomA09 bigint=(SELECT RoomID FROM dbo.Rooms WHERE PropertyID=@QAProperty AND RoomNumber=N'QA-A09');
    DECLARE @RoomA10 bigint=(SELECT RoomID FROM dbo.Rooms WHERE PropertyID=@QAProperty AND RoomNumber=N'QA-A10');

    -- Sample amenities, saves and view histories. No fake image URLs.
    INSERT dbo.RoomAmenities(RoomID,AmenityID)
    SELECT r.RoomID,a.AmenityID FROM dbo.Rooms r
      JOIN @RoomCases rc ON rc.PropertyID=r.PropertyID AND rc.RoomNumber=r.RoomNumber
      JOIN dbo.Amenities a ON a.AmenityName IN (N'Wi-Fi',N'Chỗ để xe',N'Nhà vệ sinh riêng')
    WHERE NOT EXISTS(SELECT 1 FROM dbo.RoomAmenities ra
                     WHERE ra.RoomID=r.RoomID AND ra.AmenityID=a.AmenityID);

    INSERT dbo.SavedRooms(StudentID,RoomID,SavedAt)
    SELECT t.StudentID,t.RoomID,DATEADD(DAY,-6,@Now)
    FROM (VALUES(@Student1ID,@RoomA01),(@Student2ID,@RoomA02),(@Student3ID,@RoomA03)) t(StudentID,RoomID)
    WHERE NOT EXISTS(SELECT 1 FROM dbo.SavedRooms s
          WHERE s.StudentID=t.StudentID AND s.RoomID=t.RoomID);
    INSERT dbo.RoomViewHistories(StudentID,RoomID,FirstViewedAt,LastViewedAt,ViewCount)
    SELECT t.StudentID,t.RoomID,DATEADD(DAY,-14,@Now),DATEADD(DAY,-3,@Now),t.Cnt
    FROM (VALUES(@Student1ID,@RoomA01,3),(@Student2ID,@RoomA02,4),(@Student3ID,@RoomA03,2)) t(StudentID,RoomID,Cnt)
    WHERE NOT EXISTS(SELECT 1 FROM dbo.RoomViewHistories h
          WHERE h.StudentID=t.StudentID AND h.RoomID=t.RoomID);

    -- 4. Appointments: six allowed lifecycle statuses, separate sample times.
    DECLARE @AppointmentCases TABLE(
      Code varchar(30) PRIMARY KEY, RoomID bigint, StudentID bigint,
      Status varchar(20), ScheduledOffset int, ProposedOffset int NULL,
      CreatedOffset int, RespondedOffset int NULL, Action varchar(30));
    INSERT @AppointmentCases VALUES
       ('AP-PENDING',@RoomA01,@Student1ID,'PENDING',7,NULL,-3,NULL,'CREATED'),
       ('AP-PROPOSED',@RoomA02,@Student2ID,'PROPOSED',8,9,-4,-1,'PROPOSE'),
       ('AP-CONFIRMED',@RoomA03,@Student3ID,'CONFIRMED',10,NULL,-5,-1,'CONFIRM'),
       ('AP-COMPLETED',@RoomA01,@Student2ID,'COMPLETED',-20,NULL,-40,-19,'COMPLETE'),
       ('AP-REJECTED',@RoomA02,@Student3ID,'REJECTED',-22,NULL,-40,-25,'REJECT'),
       ('AP-CANCELLED',@RoomA03,@Student1ID,'CANCELLED',-21,NULL,-40,-29,'CANCEL');

    INSERT dbo.ViewingAppointments(RoomID,StudentID,ScheduledAt,Note,Status,
      LandlordNote,RespondedAt,CreatedAt,UpdatedAt,ProposedAt)
    SELECT x.RoomID,x.StudentID,DATEADD(DAY,x.ScheduledOffset,@Now),
      N'[QA:' + x.Code + N'] Lịch xem thử nghiệm Roomify.',x.Status,
      CASE WHEN x.RespondedOffset IS NOT NULL THEN N'[QA] Phản hồi mẫu của chủ trọ.' END,
      CASE WHEN x.RespondedOffset IS NOT NULL THEN DATEADD(DAY,x.RespondedOffset,@Now) END,
      DATEADD(DAY,x.CreatedOffset,@Now),
      DATEADD(DAY,COALESCE(x.RespondedOffset,x.CreatedOffset),@Now),
      CASE WHEN x.Status='PROPOSED' THEN DATEADD(DAY,x.ProposedOffset,@Now) END
    FROM @AppointmentCases x
    WHERE NOT EXISTS(SELECT 1 FROM dbo.ViewingAppointments a
       WHERE a.Note LIKE N'[[]QA:' + x.Code + N']%');

    INSERT dbo.ViewingAppointmentHistories(AppointmentID,ActorUserID,Action,
      OldStatus,NewStatus,OldScheduledAt,NewScheduledAt,Note,CreatedAt)
    SELECT a.AppointmentID,sp.UserID,'CREATED',NULL,'PENDING',NULL,
      DATEADD(DAY,x.ScheduledOffset,@Now),N'[QA] Tạo lịch hẹn.',DATEADD(DAY,x.CreatedOffset,@Now)
    FROM @AppointmentCases x JOIN dbo.ViewingAppointments a
      ON a.Note LIKE N'[[]QA:' + x.Code + N']%'
      JOIN dbo.StudentProfiles sp ON sp.StudentID=x.StudentID
    WHERE NOT EXISTS(SELECT 1 FROM dbo.ViewingAppointmentHistories h
       WHERE h.AppointmentID=a.AppointmentID AND h.Action='CREATED');

    INSERT dbo.ViewingAppointmentHistories(AppointmentID,ActorUserID,Action,
      OldStatus,NewStatus,OldScheduledAt,NewScheduledAt,Note,CreatedAt)
    SELECT a.AppointmentID,
      CASE WHEN x.Action='CANCEL' THEN sp.UserID ELSE @Landlord1UserID END,
      x.Action,'PENDING',x.Status,
      DATEADD(DAY,x.ScheduledOffset,@Now),
      CASE WHEN x.Status='PROPOSED' THEN DATEADD(DAY,x.ProposedOffset,@Now)
           ELSE DATEADD(DAY,x.ScheduledOffset,@Now) END,
      N'[QA] Thay đổi trạng thái lịch hẹn.',DATEADD(DAY,x.RespondedOffset,@Now)
    FROM @AppointmentCases x JOIN dbo.ViewingAppointments a
      ON a.Note LIKE N'[[]QA:' + x.Code + N']%'
      JOIN dbo.StudentProfiles sp ON sp.StudentID=x.StudentID
    WHERE x.Action<>'CREATED' AND NOT EXISTS(
      SELECT 1 FROM dbo.ViewingAppointmentHistories h
      WHERE h.AppointmentID=a.AppointmentID AND h.Action=x.Action);

    -- 5. Rental request test states. A09 will produce a PENDING contract;
    --    A08 will produce a COMPLETED historical contract and HIDDEN review.
    DECLARE @RentalCases TABLE(Code varchar(30) PRIMARY KEY,RoomID bigint,
       StudentID bigint,Status varchar(20),MoveOffset int,CreatedOffset int,
       RespondedOffset int NULL,Months int);
    INSERT @RentalCases VALUES
      ('RR-PENDING',@RoomA01,@Student1ID,'PENDING',14,-2,NULL,6),
      ('RR-REJECTED',@RoomA01,@Student2ID,'REJECTED',15,-12,-9,6),
      ('RR-CANCELLED',@RoomA02,@Student3ID,'CANCELLED',16,-12,-10,12),
      ('RR-CONTRACT-PENDING',@RoomA09,@Student2ID,'APPROVED',14,-9,-7,6),
      ('RR-CONTRACT-DONE',@RoomA08,@Student1ID,'APPROVED',-165,-175,-172,4),
      ('RR-CONTRACT-CANCELLED',@RoomA10,@Student3ID,'APPROVED',-100,-120,-110,6);
    INSERT dbo.RentalRequests(RoomID,StudentID,RequestedMoveInDate,DurationMonths,
      Note,Status,LandlordNote,RespondedAt,CreatedAt,UpdatedAt)
    SELECT x.RoomID,x.StudentID,CONVERT(date,DATEADD(DAY,x.MoveOffset,@Now)),
      x.Months,N'[QA:' + x.Code + N'] Yêu cầu thuê phục vụ kiểm thử.',x.Status,
      CASE WHEN x.RespondedOffset IS NOT NULL THEN N'[QA] Phản hồi nghiệp vụ giả lập.' END,
      CASE WHEN x.RespondedOffset IS NOT NULL THEN DATEADD(DAY,x.RespondedOffset,@Now) END,
      DATEADD(DAY,x.CreatedOffset,@Now),
      DATEADD(DAY,COALESCE(x.RespondedOffset,x.CreatedOffset),@Now)
    FROM @RentalCases x
    WHERE NOT EXISTS(SELECT 1 FROM dbo.RentalRequests r
       WHERE r.Note LIKE N'[[]QA:' + x.Code + N']%')
      AND NOT (x.Status='PENDING' AND EXISTS(
         SELECT 1 FROM dbo.RentalRequests old
          WHERE old.RoomID=x.RoomID AND old.StudentID=x.StudentID AND old.Status='PENDING'));

    DECLARE @RRPend bigint=(SELECT TOP(1) RentalRequestID FROM dbo.RentalRequests
       WHERE Note LIKE N'[[]QA:RR-CONTRACT-PENDING]%');
    DECLARE @RRDone bigint=(SELECT TOP(1) RentalRequestID FROM dbo.RentalRequests
       WHERE Note LIKE N'[[]QA:RR-CONTRACT-DONE]%');
    DECLARE @RRCancel bigint=(SELECT TOP(1) RentalRequestID FROM dbo.RentalRequests
       WHERE Note LIKE N'[[]QA:RR-CONTRACT-CANCELLED]%');
    IF @RRPend IS NULL OR @RRDone IS NULL OR @RRCancel IS NULL
       THROW 51006, N'QA rental requests were not inserted.', 1;

    IF NOT EXISTS(SELECT 1 FROM dbo.RentalContracts WHERE RentalRequestID=@RRPend)
       INSERT dbo.RentalContracts(RentalRequestID,ContractCode,RoomID,StartDate,
          EndDate,MonthlyRent,DepositAmount,Terms,ContractFileURL,Status,
          CreatedAt,ActivatedAt,CompletedAt,CancelledAt)
       VALUES(@RRPend,'HD-QA-ROOMIFY-PENDING',@RoomA09,
          CONVERT(date,DATEADD(DAY,14,@Now)),CONVERT(date,DATEADD(MONTH,6,DATEADD(DAY,14,@Now))),
          2600000,1300000,N'[QA] Hợp đồng chờ sinh viên xác nhận.',NULL,'PENDING',
          DATEADD(DAY,-5,@Now),NULL,NULL,NULL);

    IF NOT EXISTS(SELECT 1 FROM dbo.RentalContracts WHERE RentalRequestID=@RRDone)
       INSERT dbo.RentalContracts(RentalRequestID,ContractCode,RoomID,StartDate,
          EndDate,MonthlyRent,DepositAmount,Terms,ContractFileURL,Status,
          CreatedAt,ActivatedAt,CompletedAt,CancelledAt)
       VALUES(@RRDone,'HD-QA-ROOMIFY-COMPLETED',@RoomA08,
          CONVERT(date,DATEADD(DAY,-165,@Now)),CONVERT(date,DATEADD(DAY,-35,@Now)),
          2500000,1250000,N'[QA] Hợp đồng đã kết thúc, minh họa lịch sử.',NULL,'COMPLETED',
          DATEADD(DAY,-170,@Now),DATEADD(DAY,-163,@Now),DATEADD(DAY,-34,@Now),NULL);

    IF NOT EXISTS(SELECT 1 FROM dbo.RentalContracts WHERE RentalRequestID=@RRCancel)
       INSERT dbo.RentalContracts(RentalRequestID,ContractCode,RoomID,StartDate,
          EndDate,MonthlyRent,DepositAmount,Terms,ContractFileURL,Status,
          CreatedAt,ActivatedAt,CompletedAt,CancelledAt)
       VALUES(@RRCancel,'HD-QA-ROOMIFY-CANCELLED',@RoomA10,
          CONVERT(date,DATEADD(DAY,-100,@Now)),CONVERT(date,DATEADD(DAY,80,@Now)),
          2700000,1350000,N'[QA] Hợp đồng hủy trước ngày kết thúc.',NULL,'CANCELLED',
          DATEADD(DAY,-108,@Now),DATEADD(DAY,-99,@Now),NULL,DATEADD(DAY,-80,@Now));

    DECLARE @ContractDone bigint=(SELECT ContractID FROM dbo.RentalContracts WHERE ContractCode='HD-QA-ROOMIFY-COMPLETED');
    DECLARE @ContractPending bigint=(SELECT ContractID FROM dbo.RentalContracts WHERE ContractCode='HD-QA-ROOMIFY-PENDING');
    IF EXISTS(SELECT 1 FROM dbo.RentalContracts c JOIN dbo.RentalRequests r
          ON r.RentalRequestID=c.RentalRequestID WHERE c.ContractCode LIKE 'HD-QA-ROOMIFY-%'
          AND c.RoomID<>r.RoomID)
       THROW 51007, N'QA contract room and rental request do not match.', 1;

    -- 6. Payment samples, tagged by Note to avoid duplicates. No fake bank proof.
    DECLARE @PaymentCases TABLE(Code varchar(35) PRIMARY KEY,ContractID bigint,
       PayType varchar(20), Amount decimal(18,2), Status varchar(20), Method varchar(30) NULL,
       DueOffset int, CreatedOffset int);
    INSERT @PaymentCases VALUES
      ('PM-QA-DEPOSIT-PAID',@ContractDone,'DEPOSIT',1250000,'PAID','BANK_TRANSFER',-160,-165),
      ('PM-QA-RENT-PAID',@ContractDone,'RENT',2500000,'PAID','CASH',-130,-140),
      ('PM-QA-UTILITY-FAILED',@ContractDone,'UTILITY',190000,'FAILED','BANK_TRANSFER',-110,-120),
      ('PM-QA-OTHER-CANCELLED',@ContractDone,'OTHER',70000,'CANCELLED',NULL,-80,-90);
    INSERT dbo.Payments(ContractID,PaymentType,Amount,DueDate,PaymentMethod,Status,
       TransactionReference,ProofImageURL,Note,ConfirmedByUserID,ConfirmedAt,PaidAt,
       CreatedAt,UpdatedAt)
    SELECT x.ContractID,x.PayType,x.Amount,CONVERT(date,DATEADD(DAY,x.DueOffset,@Now)),
       x.Method,x.Status,
       CASE WHEN x.Status='PAID' THEN 'ROOMIFY-QA-PAID-'+x.Code END,
       NULL,N'[QA:' + x.Code + N'] Thanh toán mô phỏng, KHÔNG phải giao dịch thật.',
       CASE WHEN x.Status='PAID' THEN @Landlord1UserID END,
       CASE WHEN x.Status='PAID' THEN DATEADD(DAY,x.DueOffset,@Now) END,
       CASE WHEN x.Status='PAID' THEN DATEADD(DAY,x.DueOffset,@Now) END,
       DATEADD(DAY,x.CreatedOffset,@Now),
       DATEADD(DAY,x.DueOffset,@Now)
    FROM @PaymentCases x
    WHERE NOT EXISTS(SELECT 1 FROM dbo.Payments p
       WHERE p.Note LIKE N'[[]QA:' + x.Code + N']%');
    -- Active contract already in original seed; add pending OTHER if still ACTIVE.
    INSERT dbo.Payments(ContractID,PaymentType,Amount,DueDate,PaymentMethod,Status,
       TransactionReference,ProofImageURL,Note,ConfirmedByUserID,ConfirmedAt,PaidAt,
       CreatedAt,UpdatedAt)
    SELECT TOP(1) c.ContractID,'OTHER',80000,CONVERT(date,DATEADD(DAY,8,@Now)),
       NULL,'PENDING',NULL,NULL,N'[QA:PM-OTHER-PENDING] Phí khác cần chủ trọ xử lý.',
       NULL,NULL,NULL,DATEADD(DAY,-1,@Now),@Now
    FROM dbo.RentalContracts c
    WHERE c.Status='ACTIVE' AND NOT EXISTS(SELECT 1 FROM dbo.Payments
        WHERE Note LIKE N'[[]QA:PM-OTHER-PENDING]%')
    ORDER BY c.ContractID;

    -- Overdue is represented by PENDING + DueDate in the past (not a new enum).
    INSERT dbo.Payments(ContractID,PaymentType,Amount,DueDate,PaymentMethod,Status,
       TransactionReference,ProofImageURL,Note,ConfirmedByUserID,ConfirmedAt,PaidAt,
       CreatedAt,UpdatedAt)
    SELECT TOP(1) c.ContractID,'RENT',250000,
       CONVERT(date,DATEADD(DAY,-7,@Now)),NULL,'PENDING',NULL,NULL,
       N'[QA:PM-OVERDUE] Khoản quá hạn chưa thanh toán.',NULL,NULL,NULL,
       DATEADD(DAY,-18,@Now),DATEADD(DAY,-3,@Now)
    FROM dbo.RentalContracts c
    WHERE c.Status='ACTIVE' AND NOT EXISTS(SELECT 1 FROM dbo.Payments
       WHERE Note LIKE N'[[]QA:PM-OVERDUE]%')
    ORDER BY c.ContractID;

    -- 7. A hidden review for moderation; use the completed QA contract.
    IF NOT EXISTS(SELECT 1 FROM dbo.Reviews WHERE ContractID=@ContractDone)
       INSERT dbo.Reviews(ContractID,Rating,Comment,Status,ModeratedByUserID,
                        ModeratedAt,CreatedAt,UpdatedAt)
       VALUES(@ContractDone,2,N'[QA] Đánh giá chất lượng cần kiểm duyệt.',
              'HIDDEN',@AdminUserID,DATEADD(DAY,-2,@Now),
              DATEADD(DAY,-10,@Now),DATEADD(DAY,-2,@Now));

    -- 8. Moderation report fixtures with distinct student/room pairs.
    DECLARE @ReportCases TABLE(Code varchar(20) PRIMARY KEY, RoomID bigint,
       ReporterID bigint, Status varchar(20), Reason nvarchar(255), CreatedOffset int);
    INSERT @ReportCases VALUES
      ('OPEN',@RoomA01,@Student2UserID,'OPEN',N'[QA] Báo cáo cần kiểm tra',-4),
      ('RESOLVED',@RoomA02,@Student3UserID,'RESOLVED',N'[QA] Báo cáo đã xử lý',-9),
      ('REJECTED',@RoomA03,@Student1UserID,'REJECTED',N'[QA] Báo cáo bị từ chối',-10);
    INSERT dbo.Reports(ReporterUserID,RoomID,Reason,Description,Status,AdminNote,
                      ResolvedByUserID,ResolvedAt,CreatedAt)
    SELECT x.ReporterID,x.RoomID,x.Reason,
       N'[QA] Dữ liệu mô phỏng kiểm tra kiểm duyệt báo cáo.',x.Status,
       CASE WHEN x.Status<>'OPEN' THEN N'[QA] Kết quả xử lý bởi quản trị viên.' END,
       CASE WHEN x.Status<>'OPEN' THEN @AdminUserID END,
       CASE WHEN x.Status<>'OPEN' THEN DATEADD(DAY,-1,@Now) END,
       DATEADD(DAY,x.CreatedOffset,@Now)
    FROM @ReportCases x
    WHERE NOT EXISTS(SELECT 1 FROM dbo.Reports r
                        WHERE r.Reason=x.Reason)
      AND NOT (x.Status='OPEN' AND EXISTS(SELECT 1 FROM dbo.Reports r
                        WHERE r.ReporterUserID=x.ReporterID AND r.RoomID=x.RoomID
                        AND r.Status='OPEN'));

    -- 9. Chat cases with legitimate student-to-landlord sender IDs.
    DECLARE @ConvCases TABLE(Code varchar(20),RoomID bigint,StudentID bigint,
                StudentUserID bigint,LandlordUserID bigint);
    INSERT @ConvCases VALUES
      ('CHAT-A01',@RoomA01,@Student1ID,@Student1UserID,@Landlord1UserID),
      ('CHAT-A02',@RoomA02,@Student2ID,@Student2UserID,@Landlord1UserID),
      ('CHAT-A03',@RoomA03,@Student3ID,@Student3UserID,@Landlord1UserID);
    INSERT dbo.Conversations(RoomID,StudentID,LastMessageAt,CreatedAt)
    SELECT c.RoomID,c.StudentID,DATEADD(HOUR,-2,@Now),DATEADD(DAY,-5,@Now)
    FROM @ConvCases c
    WHERE NOT EXISTS(SELECT 1 FROM dbo.Conversations old
       WHERE old.RoomID=c.RoomID AND old.StudentID=c.StudentID);

    DECLARE @MsgCases TABLE(Code varchar(20),RoomID bigint,StudentID bigint,
         StudentUserID bigint,LandlordUserID bigint);
    INSERT @MsgCases SELECT * FROM @ConvCases;
    INSERT dbo.Messages(ConversationID,SenderUserID,Content,ImageURL,
                MessageType,IsRead,ReadAt,SentAt)
    SELECT c.ConversationID,mc.StudentUserID,
       N'[QA:' + mc.Code + N':1] Em muốn xem phòng, anh/chị có thể tư vấn không ạ?',
       NULL,'TEXT',1,DATEADD(HOUR,-20,@Now),DATEADD(DAY,-2,@Now)
    FROM @MsgCases mc JOIN dbo.Conversations c
      ON c.RoomID=mc.RoomID AND c.StudentID=mc.StudentID
    WHERE NOT EXISTS(SELECT 1 FROM dbo.Messages m
       WHERE m.ConversationID=c.ConversationID AND m.Content LIKE N'[[]QA:' + mc.Code + N':1]%');
    INSERT dbo.Messages(ConversationID,SenderUserID,Content,ImageURL,
                MessageType,IsRead,ReadAt,SentAt)
    SELECT c.ConversationID,mc.LandlordUserID,
       N'[QA:' + mc.Code + N':2] Bạn có thể đặt lịch xem phòng ngay trên Roomify.',
       NULL,'TEXT',1,DATEADD(HOUR,-15,@Now),DATEADD(DAY,-1,@Now)
    FROM @MsgCases mc JOIN dbo.Conversations c
      ON c.RoomID=mc.RoomID AND c.StudentID=mc.StudentID
    WHERE NOT EXISTS(SELECT 1 FROM dbo.Messages m
       WHERE m.ConversationID=c.ConversationID AND m.Content LIKE N'[[]QA:' + mc.Code + N':2]%');
    INSERT dbo.Messages(ConversationID,SenderUserID,Content,ImageURL,
                MessageType,IsRead,ReadAt,SentAt)
    SELECT c.ConversationID,mc.StudentUserID,
       N'[QA:' + mc.Code + N':3] Em cảm ơn, em đã xem thông tin phòng.',
       NULL,'TEXT',0,NULL,DATEADD(HOUR,-2,@Now)
    FROM @MsgCases mc JOIN dbo.Conversations c
      ON c.RoomID=mc.RoomID AND c.StudentID=mc.StudentID
    WHERE NOT EXISTS(SELECT 1 FROM dbo.Messages m
       WHERE m.ConversationID=c.ConversationID AND m.Content LIKE N'[[]QA:' + mc.Code + N':3]%');

    -- 10. In-app notification, read + unread, linked to genuine QA entities.
    DECLARE @QAConvID bigint=(SELECT ConversationID FROM dbo.Conversations
        WHERE RoomID=@RoomA01 AND StudentID=@Student1ID);
    DECLARE @QAAppointmentID bigint=(SELECT TOP(1) AppointmentID FROM dbo.ViewingAppointments
        WHERE Note LIKE N'[[]QA:AP-PENDING]%');
    DECLARE @QAPaymentID bigint=(SELECT TOP(1) PaymentID FROM dbo.Payments
        WHERE Note LIKE N'[[]QA:PM-OTHER-PENDING]%');
    DECLARE @QAPaymentStudentUserID bigint=(SELECT TOP(1) sp.UserID
      FROM dbo.Payments p JOIN dbo.RentalContracts c ON c.ContractID=p.ContractID
      JOIN dbo.RentalRequests rr ON rr.RentalRequestID=c.RentalRequestID
      JOIN dbo.StudentProfiles sp ON sp.StudentID=rr.StudentID
      WHERE p.PaymentID=@QAPaymentID);
    DECLARE @QAReportID bigint=(SELECT TOP(1) ReportID FROM dbo.Reports
        WHERE Reason=N'[QA] Báo cáo cần kiểm tra');
    DECLARE @NotifyCases TABLE(UserID bigint, NotificationType varchar(50),
       Title nvarchar(255), Message nvarchar(1000), RelatedEntityType varchar(50),
       RelatedEntityID bigint, IsRead bit);
    INSERT @NotifyCases VALUES
      (@Landlord1UserID,'MESSAGE',N'[QA] Tin nhắn Landlord chưa đọc',N'Sinh viên vừa gửi tin nhắn.',
             'CONVERSATION',@QAConvID,0),
      (@Student1UserID,'APPOINTMENT',N'[QA] Lịch xem phòng',N'Lịch của bạn đang chờ xác nhận.',
             'VIEWING_APPOINTMENT',@QAAppointmentID,0),
      (@QAPaymentStudentUserID,'PAYMENT',N'[QA] Nhắc xem khoản thanh toán',N'Kiểm tra giao dịch từ Roomify.',
             'PAYMENT',@QAPaymentID,1),
      (@AdminUserID,'REPORT',N'[QA] Báo cáo chờ Admin',N'Có phản ánh phòng cần xem xét.',
             'REPORT',@QAReportID,0);
    INSERT dbo.Notifications(UserID,NotificationType,Title,Message,
       RelatedEntityType,RelatedEntityID,IsRead,ReadAt,CreatedAt)
    SELECT n.UserID,n.NotificationType,n.Title,n.Message,n.RelatedEntityType,
       n.RelatedEntityID,n.IsRead,
       CASE WHEN n.IsRead=1 THEN DATEADD(HOUR,-1,@Now) END,
       DATEADD(DAY,-1,@Now)
    FROM @NotifyCases n WHERE n.RelatedEntityID IS NOT NULL
      AND NOT EXISTS(SELECT 1 FROM dbo.Notifications existing
        WHERE existing.UserID=n.UserID AND existing.Title=n.Title);

    -- 11. Correct only demonstrably inconsistent ORIGINAL demo timestamps.
    --     No contract/payment status, credentials, verification flags are changed.
    --     If no impossible chronology is found, no changes are made.
    IF @RepairKnownSeedChronology=1
    BEGIN
        ;WITH EarliestEvent AS (
          SELECT r.RoomID, MIN(e.EventAt) AS EarliestAt
          FROM dbo.Rooms r
          CROSS APPLY (SELECT rr.CreatedAt AS EventAt FROM dbo.RentalRequests rr WHERE rr.RoomID=r.RoomID
              UNION ALL SELECT a.CreatedAt FROM dbo.ViewingAppointments a WHERE a.RoomID=r.RoomID
              UNION ALL SELECT c.CreatedAt FROM dbo.RentalContracts c WHERE c.RoomID=r.RoomID) e
          WHERE r.Description LIKE N'Dữ liệu phòng minh họa%'
          GROUP BY r.RoomID
        )
        UPDATE r SET CreatedAt=DATEADD(DAY,-10,ee.EarliestAt)
        FROM dbo.Rooms r JOIN EarliestEvent ee ON ee.RoomID=r.RoomID
        WHERE r.CreatedAt>ee.EarliestAt;

        ;WITH FirstRequest AS(
          SELECT RoomID,MIN(CreatedAt) AS FirstAt FROM dbo.RentalRequests GROUP BY RoomID
        )
        UPDATE r SET
          ReviewedAt=DATEADD(DAY,-3,f.FirstAt),
          PublishedAt=DATEADD(DAY,-2,f.FirstAt)
        FROM dbo.Rooms r JOIN FirstRequest f ON f.RoomID=r.RoomID
        WHERE r.Description LIKE N'Dữ liệu phòng minh họa%'
          AND r.ListingStatus='PUBLISHED' AND r.PublishedAt>f.FirstAt
          AND r.ReviewedByUserID IS NOT NULL;

        ;WITH FirstRoom AS(
          SELECT PropertyID,MIN(CreatedAt) AS FirstAt FROM dbo.Rooms GROUP BY PropertyID
        )
        UPDATE p SET CreatedAt=DATEADD(DAY,-10,f.FirstAt)
        FROM dbo.Properties p JOIN FirstRoom f ON f.PropertyID=p.PropertyID
        WHERE (p.Description LIKE N'%dữ liệu%' OR p.Description LIKE N'%minh họa%')
          AND p.CreatedAt>f.FirstAt;

        UPDATE p SET CreatedAt=DATEADD(DAY,-1, @Now),
                     UpdatedAt=@Now
        FROM dbo.Payments p
        WHERE p.Note LIKE N'Dữ liệu thanh toán giả lập%'
          AND p.CreatedAt>@Now;
        UPDATE p SET UpdatedAt=@Now
        FROM dbo.Payments p
        WHERE p.Note LIKE N'Dữ liệu thanh toán giả lập%'
          AND p.UpdatedAt>@Now;
    END;

    -- 12. Referential/coverage assertions. Failure rolls back all operations.
    IF EXISTS(SELECT 1 FROM dbo.RentalContracts c JOIN dbo.RentalRequests rr
        ON rr.RentalRequestID=c.RentalRequestID WHERE c.RoomID<>rr.RoomID)
       THROW 51008, N'Contract/request RoomID mismatch.', 1;
    IF EXISTS(SELECT 1 FROM dbo.Rooms r WHERE r.AvailabilityStatus='RENTED'
        AND NOT EXISTS(SELECT 1 FROM dbo.RentalContracts c
            WHERE c.RoomID=r.RoomID AND c.Status='ACTIVE'))
       THROW 51009, N'RENTED room has no ACTIVE contract.', 1;
    IF EXISTS(SELECT 1 FROM dbo.ViewingAppointments a
        WHERE (a.Status='PROPOSED' AND a.ProposedAt IS NULL)
           OR (a.Status<>'PROPOSED' AND a.ProposedAt IS NOT NULL))
       THROW 51010, N'Appointment proposed-time constraint violation.', 1;
    IF NOT EXISTS(SELECT 1 FROM dbo.Reviews WHERE Status='HIDDEN')
       THROW 51011, N'Hidden review fixture is missing.', 1;
    IF NOT EXISTS(SELECT 1 FROM dbo.Users WHERE Status='LOCKED')
       THROW 51012, N'Locked account fixture is missing.', 1;
    IF NOT EXISTS(SELECT 1 FROM dbo.Users WHERE EmailVerified=0)
       THROW 51013, N'Unverified email fixture is missing.', 1;

    COMMIT TRANSACTION;
    PRINT N'ROOMIFY QA COMPLETION: COMMIT SUCCESS. No tables or accounts deleted.';
END TRY
BEGIN CATCH
    IF XACT_STATE()<>0 ROLLBACK TRANSACTION;
    PRINT N'ROOMIFY QA COMPLETION: ALL WRITES ROLLED BACK.';
    THROW;
END CATCH;
GO

-- ============================================================================
-- READ-ONLY QA REPORT - safe to run again without reseeding
-- ============================================================================
SELECT r.RoleCode,u.Status,u.EmailVerified,COUNT(*) AS TotalAccounts
  FROM dbo.Users u JOIN dbo.Roles r ON u.RoleID=r.RoleID
  GROUP BY r.RoleCode,u.Status,u.EmailVerified
  ORDER BY r.RoleCode,u.Status,u.EmailVerified;
SELECT ListingStatus,AvailabilityStatus,GenderPreference,COUNT(*) AS Rooms
  FROM dbo.Rooms GROUP BY ListingStatus,AvailabilityStatus,GenderPreference
  ORDER BY ListingStatus,AvailabilityStatus,GenderPreference;
SELECT Status,COUNT(*) AS Total FROM dbo.ViewingAppointments GROUP BY Status ORDER BY Status;
SELECT Status,COUNT(*) AS Total FROM dbo.RentalRequests GROUP BY Status ORDER BY Status;
SELECT Status,COUNT(*) AS Total FROM dbo.RentalContracts GROUP BY Status ORDER BY Status;
SELECT PaymentType,Status,COUNT(*) AS Total FROM dbo.Payments
  GROUP BY PaymentType,Status ORDER BY PaymentType,Status;
SELECT Status,COUNT(*) AS Total FROM dbo.Reviews GROUP BY Status ORDER BY Status;
SELECT Status,COUNT(*) AS Total FROM dbo.Reports GROUP BY Status ORDER BY Status;
SELECT COUNT(DISTINCT r.RoomID) AS TotalRooms, COUNT(DISTINCT i.RoomID) AS RoomsWithImages
  FROM dbo.Rooms r LEFT JOIN dbo.RoomImages i ON i.RoomID=r.RoomID;
SELECT COUNT(*) AS MissingStudentCards FROM dbo.StudentProfiles WHERE StudentCardURL IS NULL;
SELECT COUNT(*) AS MissingLandlordIdentityDocs FROM dbo.LandlordProfiles
 WHERE IdentityDocumentURL IS NULL;
SELECT COUNT(*) AS MissingPaymentProofs FROM dbo.Payments WHERE ProofImageURL IS NULL;
SELECT COUNT(*) AS MissingContractFiles FROM dbo.RentalContracts WHERE ContractFileURL IS NULL;
-- Application-only tests: SMTP send, expiring and single-use reset tokens, 401/403,
-- login/refresh/logout, image upload/Delete Cloudinary, real transaction proof upload,
-- push token registration, concurrent booking conflicts, device/network conditions.
-- Do not plant fake tokens or claims of verified real documents into the database.
