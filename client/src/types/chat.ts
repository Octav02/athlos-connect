
export enum MessageType {
    TEXT = 'TEXT',
    SYSTEM = 'SYSTEM',
    IMAGE = 'IMAGE',
    FILE = 'FILE'
}

export interface ChatMessageDto {
    id: number;
    chatRoomId: number;
    senderId: number;
    content: string;
    sentAt: string;
    attachmentUrl?: string;
    messageType: MessageType;
    isRead: boolean;
    senderName?: string;
}

export interface ChatRoomDto {
    id: number;
    name: string;
    isGroupChat: boolean;
    createdAt: string;
    participantIds?: number[];
    lastMessage?: ChatMessageDto;
    unreadCount?: number;
}

export interface ChatParticipantDto {
    id: number;
    userId: number;
    chatRoomId: number;
    joinedAt: string;
    isAdmin: boolean;
    userName?: string;
    userFirstName?: string;
    userLastName?: string;
}

export interface CreateDirectChatRequest {
    otherUserId: number;
}

export interface CreateGroupChatRequest {
    name: string;
    participantIds: number[];
}

export interface SendMessageRequest {
    chatRoomId: number;
    content: string;
    messageType: MessageType;
    attachmentUrl?: string;
}

export interface AddParticipantsRequest {
    userIds: number[];
}

export interface ChatRoomListResponse {
    chatRooms: ChatRoomDto[];
}

export interface MessageListResponse {
    messages: ChatMessageDto[];
    totalPages: number;
    currentPage: number;
    totalMessages: number;
}

export interface ParticipantListResponse {
    participants: ChatParticipantDto[];
}

export interface TypingStatus {
    userId: number;
    chatRoomId: number;
    isTyping: boolean;
}