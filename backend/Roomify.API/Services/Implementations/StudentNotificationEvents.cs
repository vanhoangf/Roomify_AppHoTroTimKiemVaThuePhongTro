using Roomify.API.Data;
using Roomify.API.Entities;

namespace Roomify.API.Services.Implementations;

// Đưa thông báo vào cùng DbContext với nghiệp vụ, không tự commit.
internal static class StudentNotificationEvents
{
    internal static void Add(RoomifyDbContext db, long userId, string entityType,
        long entityId, string title, string message)
    {
        db.Notifications.Add(new Notification
        {
            UserId = userId,
            NotificationType = entityType,
            RelatedEntityType = entityType,
            RelatedEntityId = entityId,
            Title = title,
            Message = message,
            IsRead = false,
            ReadAt = null,
            CreatedAt = DateTime.UtcNow
        });
    }
}
