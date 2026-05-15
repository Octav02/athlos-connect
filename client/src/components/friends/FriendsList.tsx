import { FriendResponse } from '@/types/friends';
import Image from 'next/image';
import { useState, useEffect } from 'react';

interface FriendsListProps {
    friends: FriendResponse[];
    onRemoveFriend: (friendId: number) => Promise<void>;
}

export default function FriendsList({ friends, onRemoveFriend }: FriendsListProps) {
    const [selectedFriendId, setSelectedFriendId] = useState<number | null>(null);
    const [isConfirmingRemoval, setIsConfirmingRemoval] = useState(false);
    const [isRemoving, setIsRemoving] = useState(false);

    const confirmRemove = (friendId: number) => {
        setSelectedFriendId(friendId);
        setIsConfirmingRemoval(true);
    };

    const cancelRemove = () => {
        if (!isRemoving) {
            setSelectedFriendId(null);
            setIsConfirmingRemoval(false);
        }
    };

    const handleRemove = async () => {
        if (selectedFriendId && !isRemoving) {
            setIsRemoving(true);
            try {
                await onRemoveFriend(selectedFriendId);
                setIsConfirmingRemoval(false);
                setSelectedFriendId(null);
            } catch (error) {
                console.error('Error removing friend:', error);
            } finally {
                setIsRemoving(false);
            }
        }
    };

    useEffect(() => {
        const handleEscape = (e: KeyboardEvent) => {
            if (e.key === 'Escape' && !isRemoving) {
                cancelRemove();
            }
        };

        if (isConfirmingRemoval) {
            document.addEventListener('keydown', handleEscape);
            document.body.style.overflow = 'hidden';
        }

        return () => {
            document.removeEventListener('keydown', handleEscape);
            document.body.style.overflow = 'auto';
        };
    }, [isConfirmingRemoval, isRemoving]);

    const formatDate = (dateString: string) => {
        const date = new Date(dateString);
        return new Intl.DateTimeFormat('en-US', {
            month: 'short',
            day: 'numeric',
            year: 'numeric',
        }).format(date);
    };

    return (
        <div>
            <ul role="list" className="divide-y divide-gray-200">
                {friends.map((friend) => (
                    <li key={friend.id} className="py-4">
                        <div className="flex items-center justify-between">
                            <div className="flex items-center">
                                <div className="h-10 w-10 flex-shrink-0">
                                    {friend.profilePictureUrl ? (
                                        <Image
                                            className="h-10 w-10 rounded-full object-cover"
                                            src={friend.profilePictureUrl}
                                            alt={`${friend.firstName} profile`}
                                            width={40}
                                            height={40}
                                        />
                                    ) : (
                                        <div className="h-10 w-10 rounded-full bg-gray-300 flex items-center justify-center">
                                            <span className="text-sm font-medium text-gray-700">
                                                {friend.firstName.charAt(0).toUpperCase()}
                                            </span>
                                        </div>
                                    )}
                                </div>
                                <div className="ml-4">
                                    <div className="text-sm font-medium text-gray-900">{friend.firstName}</div>
                                    <div className="text-sm text-gray-500">{friend.email}</div>
                                    {friend.friendsSince && (
                                        <div className="text-xs text-gray-400">
                                            Friends since {formatDate(friend.friendsSince instanceof Date ? friend.friendsSince.toISOString() : friend.friendsSince)}
                                        </div>
                                    )}
                                </div>
                            </div>
                            <button
                                type="button"
                                onClick={() => confirmRemove(friend.id)}
                                disabled={isRemoving && selectedFriendId === friend.id}
                                className="inline-flex items-center px-2.5 py-1.5 border border-gray-300 shadow-sm text-xs font-medium rounded text-gray-700 bg-white hover:bg-gray-50 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500 disabled:opacity-50 disabled:cursor-not-allowed"
                            >
                                {isRemoving && selectedFriendId === friend.id ? 'Removing...' : 'Unfriend'}
                            </button>
                        </div>
                    </li>
                ))}
            </ul>

            {isConfirmingRemoval && selectedFriendId && (
                <div className="fixed inset-0 z-[9999] flex items-center justify-center p-4 bg-black bg-opacity-50">
                    <div
                        className="bg-white rounded-lg shadow-xl max-w-md w-full p-6 relative"
                        onClick={(e) => e.stopPropagation()}
                    >
                        <div className="text-center">
                            <div className="mx-auto flex items-center justify-center h-12 w-12 rounded-full bg-red-100 mb-4">
                                <svg
                                    className="h-6 w-6 text-red-600"
                                    xmlns="http://www.w3.org/2000/svg"
                                    fill="none"
                                    viewBox="0 0 24 24"
                                    stroke="currentColor"
                                    aria-hidden="true"
                                >
                                    <path
                                        strokeLinecap="round"
                                        strokeLinejoin="round"
                                        strokeWidth="2"
                                        d="M13 7a4 4 0 11-8 0 4 4 0 018 0zM9 14a6 6 0 00-6 6v1h12v-1a6 6 0 00-6-6zM21 12h-6"
                                    />
                                </svg>
                            </div>

                            <h3 className="text-lg font-medium text-gray-900 mb-2">
                                Remove friend
                            </h3>

                            <p className="text-sm text-gray-500 mb-6">
                                Are you sure you want to remove this person from your friends list? This action cannot be undone.
                            </p>

                            <div className="flex gap-3">
                                <button
                                    type="button"
                                    className="flex-1 px-4 py-2 text-sm font-medium text-gray-700 bg-white border border-gray-300 rounded-md hover:bg-gray-50 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500 disabled:opacity-50 disabled:cursor-not-allowed"
                                    onClick={cancelRemove}
                                    disabled={isRemoving}
                                >
                                    Cancel
                                </button>
                                <button
                                    type="button"
                                    className="flex-1 px-4 py-2 text-sm font-medium text-white bg-red-600 border border-transparent rounded-md hover:bg-red-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-red-500 disabled:opacity-50 disabled:cursor-not-allowed"
                                    onClick={handleRemove}
                                    disabled={isRemoving}
                                >
                                    {isRemoving ? 'Removing...' : 'Remove'}
                                </button>
                            </div>
                        </div>

                        <button
                            type="button"
                            className="absolute top-4 right-4 text-gray-400 hover:text-gray-600 focus:outline-none"
                            onClick={cancelRemove}
                            disabled={isRemoving}
                        >
                            <span className="sr-only">Close</span>
                            <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M6 18L18 6M6 6l12 12" />
                            </svg>
                        </button>
                    </div>
                </div>
            )}
        </div>
    );
}