export enum FriendshipStatus {
    PENDING = 'PENDING',
    ACCEPTED = 'ACCEPTED',
    REJECTED = 'REJECTED'
}

export interface FriendResponse {
    id: number;
    email: string;
    firstName: string;
    lastName: string;
    profilePictureUrl: string | null;
    friendshipId: number;
    friendsSince: Date | string;
}

export interface FriendConnectionResponse {
    id: number;
    requesterId: number;
    requesterFirstName: string;
    requesterLastName: string;
    requesterEmail: string;
    requesterProfilePictureUrl: string | null;
    addresseeId: number;
    addresseeFirstName: string;
    addresseeLastName: string;
    addresseeEmail: string;
    addresseeProfilePictureUrl: string | null;
    status: FriendshipStatus;
    createdAt: Date | string;
    updatedAt: Date | string;
}

export interface FriendRequestDto {
    addresseeId: number;
}

export interface UserSearchResponse {
    id: number;
    email: string;
    firstName: string;
    lastName: string;
    profilePictureUrl: string | null;
}