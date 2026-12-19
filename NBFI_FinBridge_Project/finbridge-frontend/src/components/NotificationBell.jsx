
import { useCallback, useEffect, useState } from "react";
import { Bell, CheckCheck, Clock, RefreshCw, X } from "lucide-react";
import api, { getErrorMessage } from "../api/api";

function NotificationBell() {
    const [notifications, setNotifications] = useState([]);
    const [unreadCount, setUnreadCount] = useState(0);
    const [isOpen, setIsOpen] = useState(false);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    // Load all notifications and unread count
    const loadNotifications = useCallback(async () => {
        try {
            setLoading(true);
            setError("");

            const [notificationResponse, countResponse] =
                await Promise.all([
                    api.get("/api/notifications"),
                    api.get("/api/notifications/unread/count")
                ]);

            setNotifications(
                Array.isArray(notificationResponse.data)
                    ? notificationResponse.data
                    : []
            );

            setUnreadCount(Number(countResponse.data) || 0);

        } catch (err) {
            console.error(
                "Notification loading failed:",
                err.response?.status,
                err.response?.data || err.message
            );

            setError(getErrorMessage(
                err,
                "Unable to load notifications."
            ));
        } finally {
            setLoading(false);
        }
    }, []);

    // Initial load and automatic refresh every 30 seconds
    useEffect(() => {
        loadNotifications();

        const intervalId = setInterval(() => {
            loadNotifications();
        }, 30000);

        return () => clearInterval(intervalId);
    }, [loadNotifications]);

    // Mark a notification as read
    const markAsRead = async (notificationId) => {
        try {
            await api.put(
                `/api/notifications/${notificationId}/read`
            );

            setNotifications((previous) =>
                previous.map((notification) =>
                    notification.id === notificationId
                        ? { ...notification, read: true, isRead: true }
                        : notification
                )
            );

            setUnreadCount((previous) =>
                Math.max(0, previous - 1)
            );

        } catch (err) {
            console.error(
                "Mark notification as read failed:",
                err.response?.status,
                err.response?.data || err.message
            );

            setError(getErrorMessage(
                err,
                "Unable to mark notification as read."
            ));
        }
    };

    // Handle notification click
    const handleNotificationClick = (notification) => {
        const alreadyRead =
            notification.isRead === true ||
            notification.read === true;

        if (!alreadyRead) {
            markAsRead(notification.id);
        }
    };

    const formatDate = (dateValue) => {
        if (!dateValue) return "";

        const date = new Date(dateValue);

        if (Number.isNaN(date.getTime())) return "";

        return date.toLocaleString("en-IN", {
            day: "2-digit",
            month: "short",
            year: "numeric",
            hour: "2-digit",
            minute: "2-digit"
        });
    };

    const isNotificationRead = (notification) => {
        return notification.isRead === true ||
            notification.read === true;
    };

    return (
        <div className="notification-container">

            {/* Notification Bell */}
            <button
                type="button"
                className="notification-bell"
                onClick={() => {
                    const nextState = !isOpen;
                    setIsOpen(nextState);

                    if (nextState) {
                        loadNotifications();
                    }
                }}
                aria-label="Notifications"
                aria-expanded={isOpen}
            >
                <Bell size={21} />

                {unreadCount > 0 && (
                    <span className="notification-badge">
                        {unreadCount > 99 ? "99+" : unreadCount}
                    </span>
                )}
            </button>

            {/* Notification Dropdown */}
            {isOpen && (
                <div className="notification-dropdown">

                    <div className="notification-header">
                        <div>
                            <h3>Notifications</h3>
                            <span>
                                {unreadCount} unread
                            </span>
                        </div>

                        <div className="notification-header-actions">
                            <button
                                type="button"
                                onClick={loadNotifications}
                                title="Refresh notifications"
                                disabled={loading}
                            >
                                <RefreshCw
                                    size={17}
                                    className={loading ? "spin" : ""}
                                />
                            </button>

                            <button
                                type="button"
                                onClick={() => setIsOpen(false)}
                                title="Close notifications"
                            >
                                <X size={19} />
                            </button>
                        </div>
                    </div>

                    {error && (
                        <div className="notification-error">
                            {error}
                        </div>
                    )}

                    <div className="notification-list">

                        {loading && notifications.length === 0 && (
                            <div className="notification-empty">
                                Loading notifications...
                            </div>
                        )}

                        {!loading && notifications.length === 0 && !error && (
                            <div className="notification-empty">
                                <Bell size={28} />
                                <p>No notifications yet.</p>
                            </div>
                        )}

                        {notifications.map((notification) => {
                            const read =
                                isNotificationRead(notification);

                            return (
                                <div
                                    key={notification.id}
                                    className={`notification-item ${
                                        read ? "read" : "unread"
                                    }`}
                                    onClick={() =>
                                        handleNotificationClick(notification)
                                    }
                                >
                                    <div className="notification-icon">
                                        <Bell size={17} />
                                    </div>

                                    <div className="notification-content">
                                        <p>
                                            {notification.message}
                                        </p>

                                        <span className="notification-time">
                                            <Clock size={13} />
                                            {formatDate(
                                                notification.createdAt
                                            )}
                                        </span>
                                    </div>

                                    {!read && (
                                        <button
                                            type="button"
                                            className="notification-mark-read"
                                            title="Mark as read"
                                            onClick={(event) => {
                                                event.stopPropagation();
                                                markAsRead(notification.id);
                                            }}
                                        >
                                            <CheckCheck size={17} />
                                        </button>
                                    )}
                                </div>
                            );
                        })}

                    </div>

                    <div className="notification-footer">
                        <button
                            type="button"
                            onClick={loadNotifications}
                        >
                            Refresh notifications
                        </button>
                    </div>

                </div>
            )}
        </div>
    );
}

export default NotificationBell;
