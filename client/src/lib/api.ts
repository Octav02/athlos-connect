import axios, { AxiosInstance } from 'axios';
import {createLogger} from './logger';
import {FriendConnectionResponse, FriendResponse, UserSearchResponse} from '@/types/friends';
import {
    ChatMessageDto,
    ChatRoomDto,
    CreateDirectChatRequest,
    CreateGroupChatRequest,
    AddParticipantsRequest,
    ChatParticipantDto
} from '@/types/chat';

const logger = createLogger('API');

const apiUrl = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080';
logger.info(`API URL configured as: ${apiUrl}`);

const chatServiceUrl = process.env.NEXT_PUBLIC_CHAT_SERVICE_URL || 'http://localhost:8080';
logger.info(`Chat service URL configured as: ${chatServiceUrl}`);

const api = axios.create({
    baseURL: apiUrl,
    headers: {
        'Content-Type': 'application/json',
    },
    withCredentials: true
});

const chatApiClient = axios.create({
    baseURL: chatServiceUrl,
    headers: {
        'Content-Type': 'application/json',
    },
    withCredentials: true
});

const configureAuthInterceptor = (axiosInstance: AxiosInstance) => {
    axiosInstance.interceptors.request.use(
        (config) => {
            const token = localStorage.getItem('token');
            if (token) {
                config.headers.Authorization = `Bearer ${token}`;
                const userData = localStorage.getItem('user');
                if (userData) {
                    const user = JSON.parse(userData);
                    config.headers['X-User-Id'] = user.id;
                }
            }

            logger.info(`Request to ${config.baseURL}${config.url}: ${config.method?.toUpperCase()}`, {
                headers: config.headers,
                data: config.data,
            });
            return config;
        },
        (error) => {
            logger.error('Request error', error);
            return Promise.reject(error);
        }
    );
};

configureAuthInterceptor(api);
configureAuthInterceptor(chatApiClient);

export interface EventDto {
    id?: number;
    title: string;
    description?: string;
    activityType: string;
    startTime: string;
    endTime: string;
    capacity: number;
    locationName: string;
    latitude: number;
    longitude: number;
    address?: string;
    city?: string;
    state?: string;
    zipCode?: string;
    status?: string;
    createdAt?: string;
    updatedAt?: string;
    creatorId?: number;
    participantCount?: number;
}

export interface EventParticipantDto {
    id?: number;
    eventId: number;
    userId: number;
    status: string;
    registeredAt?: string;
    updatedAt?: string;
}

const configureResponseInterceptor = (axiosInstance: AxiosInstance) => {
    axiosInstance.interceptors.response.use(
        (response) => {
            logger.info(`Response: ${response.status} ${response.config.url}`);
            return response;
        },
        (error) => {
            const status = error.response?.status;
            const url = error.config?.url || 'unknown';
            const data = error.response?.data;
            const message = error.message;

            logger.error(`Response error: ${url}`, {
                status,
                data,
                message,
            });

            if (status === 401) {
                localStorage.removeItem('token');
                localStorage.removeItem('user');
                console.log( 'Unauthorized - token expired or invalid');

                const currentPath = window.location.pathname;
                const publicRoutes = ['/', '/auth/login', '/auth/register'];

                if (!publicRoutes.includes(currentPath)) {
                    logger.info('Redirecting to login due to authentication failure');
                    window.location.href = '/';
                }
            }

            return Promise.reject(error);
        }
    );
};

configureResponseInterceptor(api);
configureResponseInterceptor(chatApiClient);

export const friendsApi = {
    getFriends: (userId: number): Promise<{ data: FriendResponse[] }> =>
        api.get(`/api/users/${userId}/friends`),

    getReceivedRequests: (userId: number): Promise<{ data: FriendConnectionResponse[] }> =>
        api.get(`/api/users/${userId}/friends/requests/received`),

    getSentRequests: (userId: number): Promise<{ data: FriendConnectionResponse[] }> =>
        api.get(`/api/users/${userId}/friends/requests/sent`),

    sendFriendRequest: (userId: number, addresseeId: number): Promise<{ data: FriendConnectionResponse }> =>
        api.post(`/api/users/${userId}/friends/requests`, { addresseeId }),

    acceptFriendRequest: (userId: number, connectionId: number): Promise<{ data: FriendConnectionResponse }> =>
        api.put(`/api/users/${userId}/friends/requests/${connectionId}/accept`),

    rejectFriendRequest: (userId: number, connectionId: number): Promise<{ data: FriendConnectionResponse }> =>
        api.put(`/api/users/${userId}/friends/requests/${connectionId}/reject`),

    cancelFriendRequest: (userId: number, connectionId: number): Promise<void> =>
        api.delete(`/api/users/${userId}/friends/requests/${connectionId}`),

    removeFriend: (userId: number, friendId: number): Promise<void> =>
        api.delete(`/api/users/${userId}/friends/${friendId}`),

    searchUsers: (query: string): Promise<{ data: UserSearchResponse[] }> =>
        api.get(`/api/users/search?query=${encodeURIComponent(query)}`),
};

export const eventsApi = {
    getEvents: (page = 0, size = 10): Promise<{ data: { content: EventDto[], totalElements: number } }> =>
        api.get(`/api/events?page=${page}&size=${size}`),

    getNearbyEvents: (latitude: number, longitude: number, radiusInKm = 10, page = 0, size = 10): Promise<{ data: { content: EventDto[], totalElements: number } }> =>
        api.get(`/api/events/nearby?latitude=${latitude}&longitude=${longitude}&radiusInKm=${radiusInKm}&page=${page}&size=${size}`),

    getEventsByActivity: (activityType: string, page = 0, size = 10): Promise<{ data: { content: EventDto[], totalElements: number } }> =>
        api.get(`/api/events/byActivity?activityType=${activityType}&page=${page}&size=${size}`),

    getCreatedEvents: (page = 0, size = 10): Promise<{ data: { content: EventDto[], totalElements: number } }> =>
        api.get(`/api/events/created?page=${page}&size=${size}`),

    getEvent: (id: number): Promise<{ data: EventDto }> =>
        api.get(`/api/events/${id}`),

    createEvent: (event: EventDto): Promise<{ data: EventDto }> =>
        api.post('/api/events', event),

    updateEvent: (id: number, event: EventDto): Promise<{ data: EventDto }> =>
        api.put(`/api/events/${id}`, event),

    cancelEvent: (id: number): Promise<{ data: EventDto }> =>
        api.delete(`/api/events/${id}`),

    registerForEvent: (eventId: number): Promise<{ data: EventParticipantDto }> =>
        api.post(`/api/events/${eventId}/participants`),

    unregisterFromEvent: (eventId: number): Promise<void> =>
        api.delete(`/api/events/${eventId}/participants`),

    getEventParticipants: (eventId: number, page = 0, size = 10): Promise<{ data: { content: EventParticipantDto[], totalElements: number } }> =>
        api.get(`/api/events/${eventId}/participants?page=${page}&size=${size}`),

    getUserEvents: (page = 0, size = 10): Promise<{ data: { content: EventParticipantDto[], totalElements: number } }> =>
        api.get(`/api/events/my-events?page=${page}&size=${size}`),

    getUserUpcomingEvents: (page = 0, size = 10): Promise<{ data: { content: EventParticipantDto[], totalElements: number } }> =>
        api.get(`/api/events/my-upcoming-events?page=${page}&size=${size}`),
};

export const chatApi = {
    getChatRooms: (): Promise<{ data: { chatRooms: ChatRoomDto[] } }> =>
        chatApiClient.get('/api/chats'),

    getChatParticipants: (chatRoomId: number): Promise<{ data: { participants: ChatParticipantDto[] } }> =>
        chatApiClient.get(`/api/chats/${chatRoomId}/participants`),

    createDirectChat: (otherUserId: number): Promise<{ data: ChatRoomDto }> =>
        chatApiClient.post(`/api/chats/user/${otherUserId}`),

    createGroupChat: (request: CreateGroupChatRequest): Promise<{ data: ChatRoomDto }> =>
        chatApiClient.post('/api/chats/group', request),

    getChatMessages: (chatRoomId: number, page = 0, size = 20): Promise<{ data: { messages: ChatMessageDto[], totalPages: number, currentPage: number, totalMessages: number } }> =>
        chatApiClient.get(`/api/chats/${chatRoomId}/messages?page=${page}&size=${size}`),

    sendMessage: (chatRoomId: number, content: string, messageType = 'TEXT', attachmentUrl?: string): Promise<{ data: ChatMessageDto }> =>
        chatApiClient.post(`/api/chats/${chatRoomId}/messages`, {
            chatRoomId,
            content,
            messageType,
            attachmentUrl
        }),

    addParticipants: (chatRoomId: number, userIds: number[]): Promise<{ data: { participants: any[] } }> =>
        chatApiClient.post(`/api/chats/${chatRoomId}/participants`, { userIds }),

    removeParticipant: (chatRoomId: number, participantId: number): Promise<void> =>
        chatApiClient.delete(`/api/chats/${chatRoomId}/participants/${participantId}`),

    leaveChat: (chatRoomId: number): Promise<void> =>
        chatApiClient.delete(`/api/chats/${chatRoomId}/leave`),

    markAsRead: (chatRoomId: number): Promise<void> =>
        chatApiClient.put(`/api/chats/${chatRoomId}/read`),
};

export default api;