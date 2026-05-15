'use client'

import React, { useState, useEffect, useRef } from 'react'
import { useAuth } from '@/context/AuthContext'
import { useChat } from '@/context/ChatContext'
import { chatApi, friendsApi } from '@/lib/api'
import { ChatMessageDto, MessageType, ChatParticipantDto } from '@/types/chat'
import { FriendResponse } from '@/types/friends'
import { createLogger } from '@/lib/logger'
import MessageBubble from './MessageBubble'
import MessageInput from './MessageInput'

interface ChatWindowProps {
    chatRoomId: number
    chatRoomName: string
    isGroupChat: boolean
    participantIds?: number[]
    onChatLeft?: (chatRoomId: number) => void
}

const logger = createLogger('ChatWindow')

const ChatWindow: React.FC<ChatWindowProps> = ({
                                                   chatRoomId,
                                                   chatRoomName,
                                                   isGroupChat,
                                                   participantIds = [],
                                                   onChatLeft
                                               }) => {
    const { user } = useAuth()
    const { subscribeToChatRoom, subscribeToTypingStatus, sendMessage, joinChatRoom } = useChat()
    const [messages, setMessages] = useState<ChatMessageDto[]>([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState<string | null>(null)
    const [page, setPage] = useState(0)
    const [hasMore, setHasMore] = useState(true)
    const [typingUsers, setTypingUsers] = useState<number[]>([])
    const [showParticipants, setShowParticipants] = useState(false)
    const [participants, setParticipants] = useState<ChatParticipantDto[]>([])
    const [loadingParticipants, setLoadingParticipants] = useState(false)
    const [participantsError, setParticipantsError] = useState<string | null>(null)
    const [participantsLoaded, setParticipantsLoaded] = useState(false)
    const [showLeaveConfirm, setShowLeaveConfirm] = useState(false)
    const [isLeavingChat, setIsLeavingChat] = useState(false)

    const [showAddMembers, setShowAddMembers] = useState(false)
    const [friends, setFriends] = useState<FriendResponse[]>([])
    const [availableFriends, setAvailableFriends] = useState<FriendResponse[]>([])
    const [selectedFriends, setSelectedFriends] = useState<number[]>([])
    const [isAddingMembers, setIsAddingMembers] = useState(false)
    const [addMembersError, setAddMembersError] = useState<string | null>(null)

    const messagesEndRef = useRef<HTMLDivElement>(null)
    const messagesContainerRef = useRef<HTMLDivElement>(null)
    const participantsRef = useRef<HTMLDivElement>(null)
    const leaveConfirmRef = useRef<HTMLDivElement>(null)
    const addMembersRef = useRef<HTMLDivElement>(null)
    const loadingParticipantsRef = useRef(false)

    useEffect(() => {
        loadMessages()
        markMessagesAsRead()
        joinChatRoom(chatRoomId)
        setParticipants([])
        setParticipantsLoaded(false)
        setParticipantsError(null)
        setShowParticipants(false)
        setShowLeaveConfirm(false)
        setShowAddMembers(false)
        setError(null)
        setSelectedFriends([])
        setAddMembersError(null)
    }, [chatRoomId])

    useEffect(() => {
        if (user && isGroupChat) {
            loadFriends()
        }
    }, [user, isGroupChat])

    useEffect(() => {
        if (friends.length > 0 && participants.length > 0) {
            const participantUserIds = participants.map(p => p.userId)
            const available = friends.filter(friend => !participantUserIds.includes(friend.id))
            setAvailableFriends(available)
        }
    }, [friends, participants])

    useEffect(() => {
        const handleClickOutside = (event: MouseEvent) => {
            if (participantsRef.current && !participantsRef.current.contains(event.target as Node)) {
                setShowParticipants(false)
            }
            if (leaveConfirmRef.current && !leaveConfirmRef.current.contains(event.target as Node)) {
                setShowLeaveConfirm(false)
            }
            if (addMembersRef.current && !addMembersRef.current.contains(event.target as Node)) {
                setShowAddMembers(false)
            }
        }

        if (showParticipants || showLeaveConfirm || showAddMembers) {
            document.addEventListener('mousedown', handleClickOutside)
            return () => document.removeEventListener('mousedown', handleClickOutside)
        }
    }, [showParticipants, showLeaveConfirm, showAddMembers])

    useEffect(() => {
        const unsubscribe = subscribeToChatRoom(chatRoomId, (message) => {
            setMessages(prev => [...prev, message])
            scrollToBottom()
            if (message.senderId !== user?.id) {
                markMessagesAsRead()
            }
        })

        const unsubscribeTyping = subscribeToTypingStatus(chatRoomId, (status) => {
            if (status.isTyping && status.userId !== user?.id) {
                setTypingUsers(prev => [...prev, status.userId])
            } else {
                setTypingUsers(prev => prev.filter(id => id !== status.userId))
            }
        })

        return () => {
            unsubscribe()
            unsubscribeTyping()
        }
    }, [chatRoomId, subscribeToChatRoom, subscribeToTypingStatus, user])

    useEffect(() => {
        if (messages.length > 0) {
            scrollToBottom()
        }
    }, [messages.length])

    const loadMessages = async (loadMore = false) => {
        try {
            setLoading(true)
            setError(null)

            const pageToLoad = loadMore ? page + 1 : 0
            const response = await chatApi.getChatMessages(chatRoomId, pageToLoad)

            const newMessages = response.data.messages
            const ordered = [...newMessages].reverse()

            if (loadMore) {
                setMessages(prev => [...ordered, ...prev])
                setPage(pageToLoad)
            } else {
                setMessages(ordered)
                setPage(0)
            }

            setHasMore(pageToLoad < response.data.totalPages - 1)
        } catch (err) {
            logger.error('Error loading messages', err)
            setError('Failed to load messages')
        } finally {
            setLoading(false)
        }
    }

    const loadFriends = async () => {
        if (!user) return

        try {
            const response = await friendsApi.getFriends(user.id)
            setFriends(response.data)
        } catch (err) {
            logger.error('Error loading friends', err)
        }
    }

    const loadChatParticipants = async () => {
        if (!user) return

        if (loadingParticipantsRef.current) {
            logger.info('Participants loading already in progress, skipping duplicate call')
            return
        }

        loadingParticipantsRef.current = true
        setLoadingParticipants(true)
        setParticipantsError(null)

        try {
            logger.info(`Loading participants for chat room ${chatRoomId}`)
            const response = await chatApi.getChatParticipants(chatRoomId)

            logger.info('Participants API response:', response.data)
            setParticipants(response.data.participants || [])
            setParticipantsLoaded(true)

        } catch (err) {
            logger.error('Error loading chat participants', err)
            setParticipantsError('Failed to load participants')
            console.error('Error loading chat participants:', err)

            if (participantIds.length > 0) {
                logger.info('Using fallback participant IDs:', participantIds)
                const fallbackParticipants: ChatParticipantDto[] = participantIds.map(id => ({
                    id: 0,
                    userId: id,
                    chatRoomId: chatRoomId,
                    joinedAt: new Date().toISOString(),
                    isAdmin: false,
                    userName: id === user.id ? `${user.firstName} ${user.lastName} (You)` : `User ${id}`,
                    userFirstName: id === user.id ? user.firstName : 'User',
                    userLastName: id === user.id ? user.lastName : `${id}`
                }))
                setParticipants(fallbackParticipants)
                setParticipantsLoaded(true)
            }
        } finally {
            setLoadingParticipants(false)
            loadingParticipantsRef.current = false
        }
    }

    const handleAddMembers = async () => {
        if (selectedFriends.length === 0) {
            setAddMembersError('Please select at least one friend to add')
            return
        }

        setIsAddingMembers(true)
        setAddMembersError(null)

        try {
            await chatApi.addParticipants(chatRoomId, selectedFriends)

            await loadChatParticipants()

            setSelectedFriends([])
            setShowAddMembers(false)

            logger.info(`Successfully added ${selectedFriends.length} members to chat room ${chatRoomId}`)
        } catch (err) {
            logger.error('Error adding members to chat', err)
            setAddMembersError('Failed to add members. Please try again.')
        } finally {
            setIsAddingMembers(false)
        }
    }

    const markMessagesAsRead = async () => {
        try {
            await chatApi.markAsRead(chatRoomId)
        } catch (err) {
            logger.error('Error marking messages as read', err)
        }
    }

    const handleSendMessage = (content: string, messageType = MessageType.TEXT, attachmentUrl?: string) => {
        if (!content.trim()) return
        sendMessage(chatRoomId, content, messageType, attachmentUrl)
    }

    const handleLeaveChat = async () => {
        if (!user) return

        setIsLeavingChat(true)
        setError(null)

        try {
            logger.info(`User ${user.id} leaving chat room ${chatRoomId}`)
            await chatApi.leaveChat(chatRoomId)

            if (onChatLeft) {
                onChatLeft(chatRoomId)
            }

            setShowLeaveConfirm(false)
            setMessages([])
            setParticipants([])
            setParticipantsLoaded(false)

            logger.info(`Successfully left chat room ${chatRoomId}`)
        } catch (err) {
            logger.error('Error leaving chat', err)
            setError('Failed to leave chat. Please try again.')
        } finally {
            setIsLeavingChat(false)
        }
    }

    const loadMoreMessages = () => {
        if (!loading && hasMore) {
            loadMessages(true)
        }
    }

    const scrollToBottom = () => {
        messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' })
    }

    const toggleParticipants = () => {
        const newShowState = !showParticipants
        setShowParticipants(newShowState)

        if (newShowState) {
            setShowLeaveConfirm(false)
            setShowAddMembers(false)
        }

        if (newShowState && !participantsLoaded && !loadingParticipantsRef.current) {
            logger.info('Loading participants on dropdown open')
            loadChatParticipants()
        }
    }

    const toggleLeaveConfirm = () => {
        const newShowState = !showLeaveConfirm
        setShowLeaveConfirm(newShowState)

        if (newShowState) {
            setShowParticipants(false)
            setShowAddMembers(false)
        }
    }

    const toggleAddMembers = () => {
        const newShowState = !showAddMembers
        setShowAddMembers(newShowState)

        if (newShowState) {
            setShowParticipants(false)
            setShowLeaveConfirm(false)
            setSelectedFriends([])
            setAddMembersError(null)
        }
    }

    const toggleFriendSelection = (friendId: number) => {
        setSelectedFriends(prev =>
            prev.includes(friendId)
                ? prev.filter(id => id !== friendId)
                : [...prev, friendId]
        )
    }

    const refreshParticipants = () => {
        logger.info('Manually refreshing participants')
        setParticipantsLoaded(false)
        loadChatParticipants()
    }

    const getParticipantDisplayName = (participant: ChatParticipantDto): string => {
        if (participant.userName) {
            return participant.userId === user?.id ? `${participant.userName} (You)` : participant.userName
        }

        if (participant.userFirstName && participant.userLastName) {
            const fullName = `${participant.userFirstName} ${participant.userLastName}`
            return participant.userId === user?.id ? `${fullName} (You)` : fullName
        }

        return participant.userId === user?.id ? `You` : `User ${participant.userId}`
    }

    const getParticipantInitials = (participant: ChatParticipantDto): string => {
        if (participant.userFirstName) {
            return participant.userFirstName.charAt(0).toUpperCase()
        }

        if (participant.userName) {
            return participant.userName.charAt(0).toUpperCase()
        }

        return 'U'
    }

    const isCurrentUserAdmin = participants.some(p => p.userId === user?.id && p.isAdmin)

    return (
        <div className="flex flex-col h-full">
            {/* Chat header */}
            <div className="bg-white border-b px-4 py-3 flex justify-between items-center">
                <div className="flex-1">
                    <h3 className="text-lg font-medium text-gray-900">{chatRoomName}</h3>
                    {isGroupChat && (
                        <span className="text-xs text-gray-500">
                            Group Chat • {participantsLoaded ? participants.length : participantIds.length} member{(participantsLoaded ? participants.length : participantIds.length) !== 1 ? 's' : ''}
                        </span>
                    )}
                </div>

                <div className="flex items-center space-x-2">
                    {isGroupChat && isCurrentUserAdmin && (
                        <div className="relative" ref={addMembersRef}>
                            <button
                                onClick={toggleAddMembers}
                                className="inline-flex items-center p-2 border border-gray-300 rounded-md text-gray-500 hover:bg-gray-50 hover:text-gray-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500"
                                title="Add members"
                            >
                                <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5" viewBox="0 0 20 20" fill="currentColor">
                                    <path d="M8 9a3 3 0 100-6 3 3 0 000 6zM8 11a6 6 0 016 6H2a6 6 0 016-6zM16 7a1 1 0 10-2 0v1h-1a1 1 0 100 2h1v1a1 1 0 102 0v-1h1a1 1 0 100-2h-1V7z" />
                                </svg>
                            </button>

                            {showAddMembers && (
                                <div className="absolute right-0 mt-2 w-80 bg-white rounded-lg shadow-lg border border-gray-200 z-50">
                                    <div className="p-3 border-b border-gray-200">
                                        <h4 className="text-sm font-medium text-gray-900">Add Members</h4>
                                    </div>

                                    <div className="max-h-80 overflow-y-auto p-3">
                                        {addMembersError && (
                                            <div className="mb-3 p-2 bg-red-50 text-red-700 text-sm rounded">
                                                {addMembersError}
                                            </div>
                                        )}

                                        {availableFriends.length === 0 ? (
                                            <div className="text-center py-4">
                                                <p className="text-sm text-gray-500">No friends available to add</p>
                                                <p className="text-xs text-gray-400 mt-1">
                                                    All your friends are already in this group
                                                </p>
                                            </div>
                                        ) : (
                                            <>
                                                <p className="text-xs text-gray-500 mb-3">
                                                    Select friends to add to the group:
                                                </p>
                                                <div className="space-y-2">
                                                    {availableFriends.map((friend) => (
                                                        <div key={friend.id} className="flex items-center">
                                                            <input
                                                                type="checkbox"
                                                                id={`friend-${friend.id}`}
                                                                checked={selectedFriends.includes(friend.id)}
                                                                onChange={() => toggleFriendSelection(friend.id)}
                                                                className="mr-3 h-4 w-4 text-blue-600 focus:ring-blue-500 border-gray-300 rounded"
                                                                disabled={isAddingMembers}
                                                            />
                                                            <label
                                                                htmlFor={`friend-${friend.id}`}
                                                                className="flex items-center flex-1 cursor-pointer"
                                                            >
                                                                <div className="w-8 h-8 bg-blue-100 text-blue-600 rounded-full flex items-center justify-center mr-3">
                                                                    {friend.firstName.charAt(0)}
                                                                </div>
                                                                <div>
                                                                    <p className="text-sm font-medium text-gray-900">
                                                                        {friend.firstName} {friend.lastName}
                                                                    </p>
                                                                    <p className="text-xs text-gray-500">{friend.email}</p>
                                                                </div>
                                                            </label>
                                                        </div>
                                                    ))}
                                                </div>
                                            </>
                                        )}
                                    </div>

                                    {availableFriends.length > 0 && (
                                        <div className="p-3 border-t border-gray-200 flex justify-end space-x-2">
                                            <button
                                                onClick={() => {
                                                    setShowAddMembers(false)
                                                    setSelectedFriends([])
                                                    setAddMembersError(null)
                                                }}
                                                className="px-3 py-2 text-sm text-gray-600 hover:text-gray-800 focus:outline-none"
                                                disabled={isAddingMembers}
                                            >
                                                Cancel
                                            </button>
                                            <button
                                                onClick={handleAddMembers}
                                                disabled={selectedFriends.length === 0 || isAddingMembers}
                                                className="px-3 py-2 text-sm bg-blue-600 text-white rounded-md hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-blue-500 disabled:opacity-50 disabled:cursor-not-allowed"
                                            >
                                                {isAddingMembers ? 'Adding...' : `Add ${selectedFriends.length} Member${selectedFriends.length !== 1 ? 's' : ''}`}
                                            </button>
                                        </div>
                                    )}
                                </div>
                            )}
                        </div>
                    )}

                    <div className="relative" ref={participantsRef}>
                        <button
                            onClick={toggleParticipants}
                            className="inline-flex items-center p-2 border border-gray-300 rounded-md text-gray-500 hover:bg-gray-50 hover:text-gray-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500"
                            title="View participants"
                        >
                            <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5" viewBox="0 0 20 20"
                                 fill="currentColor">
                                <path
                                    d="M13 6a3 3 0 11-6 0 3 3 0 016 0zM18 8a2 2 0 11-4 0 2 2 0 014 0zM14 15a4 4 0 00-8 0v3h8v-3zM6 8a2 2 0 11-4 0 2 2 0 014 0zM16 18v-3a5.972 5.972 0 00-.75-2.906A3.005 3.005 0 0119 15v3h-3zM4.75 12.094A5.973 5.973 0 004 15v3H1v-3a3 3 0 013.75-2.906z"/>
                            </svg>
                        </button>

                        {/* Participants dropdown */}
                        {showParticipants && (
                            <div className="absolute right-0 mt-2 w-80 bg-white rounded-lg shadow-lg border border-gray-200 z-50">
                                <div className="p-3 border-b border-gray-200">
                                    <div className="flex justify-between items-center">
                                        <h4 className="text-sm font-medium text-gray-900">
                                            Participants ({participantsLoaded ? participants.length : '?'})
                                        </h4>
                                    </div>
                                </div>

                                <div className="max-h-80 overflow-y-auto">
                                    {loadingParticipants ? (
                                        <div className="p-4 text-center">
                                            <div className="inline-block animate-spin rounded-full h-4 w-4 border-t-2 border-b-2 border-blue-500"></div>
                                            <span className="ml-2 text-sm text-gray-500">Loading participants...</span>
                                        </div>
                                    ) : participantsError ? (
                                        <div className="p-4 text-center">
                                            <p className="text-sm text-red-600 mb-2">{participantsError}</p>
                                            <button
                                                onClick={refreshParticipants}
                                                className="text-xs text-blue-600 hover:text-blue-800"
                                            >
                                                Try again
                                            </button>
                                        </div>
                                    ) : !participantsLoaded ? (
                                        <div className="p-4 text-center">
                                            <p className="text-sm text-gray-500 mb-2">Click to load participants</p>
                                            <button
                                                onClick={loadChatParticipants}
                                                className="text-xs text-blue-600 hover:text-blue-800"
                                            >
                                                Load participants
                                            </button>
                                        </div>
                                    ) : participants.length === 0 ? (
                                        <div className="p-4 text-center text-gray-500 text-sm">
                                            <p>No participants found</p>
                                            <p className="text-xs mt-1 text-gray-400">
                                                Chat ID: {chatRoomId}
                                            </p>
                                        </div>
                                    ) : (
                                        <div className="py-2">
                                            {participants.map((participant) => (
                                                <div key={participant.id || participant.userId} className="px-3 py-2 hover:bg-gray-50 flex items-center justify-between">
                                                    <div className="flex items-center">
                                                        <div className="w-8 h-8 bg-blue-100 text-blue-600 rounded-full flex items-center justify-center mr-3">
                                                            {getParticipantInitials(participant)}
                                                        </div>
                                                        <div className="flex-1">
                                                            <p className="text-sm font-medium text-gray-900">
                                                                {getParticipantDisplayName(participant)}
                                                            </p>
                                                            <p className="text-xs text-gray-500">
                                                                Joined {new Date(participant.joinedAt).toLocaleDateString()}
                                                            </p>
                                                        </div>
                                                    </div>
                                                    {participant.isAdmin && (
                                                        <span className="inline-flex items-center px-2 py-1 rounded-full text-xs font-medium bg-blue-100 text-blue-800">
                                                            Admin
                                                        </span>
                                                    )}
                                                </div>
                                            ))}
                                        </div>
                                    )}
                                </div>
                            </div>
                        )}
                    </div>

                    <div className="relative" ref={leaveConfirmRef}>
                        <button
                            onClick={toggleLeaveConfirm}
                            className="inline-flex items-center p-2 border border-red-300 rounded-md text-red-500 hover:bg-red-50 hover:text-red-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-red-500"
                            title={isGroupChat ? "Leave group" : "Leave chat"}
                            disabled={isLeavingChat}
                        >
                            <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1" />
                            </svg>
                        </button>

                        {showLeaveConfirm && (
                            <div className="absolute right-0 mt-2 w-72 bg-white rounded-lg shadow-lg border border-gray-200 z-50">
                                <div className="p-4">
                                    <h4 className="text-sm font-medium text-gray-900 mb-2">
                                        {isGroupChat ? 'Leave Group' : 'Leave Chat'}
                                    </h4>
                                    <p className="text-sm text-gray-600 mb-4">
                                        {isGroupChat
                                            ? 'Are you sure you want to leave this group? You will need to be re-added to join again.'
                                            : 'Are you sure you want to leave this chat?'
                                        }
                                    </p>
                                    <div className="flex justify-end space-x-2">
                                        <button
                                            onClick={() => setShowLeaveConfirm(false)}
                                            className="px-3 py-2 text-sm text-gray-600 hover:text-gray-800 focus:outline-none"
                                            disabled={isLeavingChat}
                                        >
                                            Cancel
                                        </button>
                                        <button
                                            onClick={handleLeaveChat}
                                            disabled={isLeavingChat}
                                            className="px-3 py-2 text-sm bg-red-600 text-white rounded-md hover:bg-red-700 focus:outline-none focus:ring-2 focus:ring-red-500 disabled:opacity-50 disabled:cursor-not-allowed"
                                        >
                                            {isLeavingChat ? 'Leaving...' : 'Leave'}
                                        </button>
                                    </div>
                                </div>
                            </div>
                        )}
                    </div>
                </div>
            </div>

            {error && (
                <div className="bg-red-50 border-l-4 border-red-400 p-3">
                    <div className="flex">
                        <div className="flex-1">
                            <p className="text-sm text-red-700">{error}</p>
                        </div>
                        <button
                            onClick={() => setError(null)}
                            className="text-red-400 hover:text-red-600"
                        >
                            <svg className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
                            </svg>
                        </button>
                    </div>
                </div>
            )}

            <div
                ref={messagesContainerRef}
                className="flex-1 overflow-y-auto p-4 space-y-4"
                onScroll={(e) => {
                    const target = e.currentTarget
                    if (target.scrollTop === 0 && !loading && hasMore) {
                        loadMoreMessages()
                    }
                }}
            >
                {loading && page === 0 ? (
                    <div className="flex justify-center items-center h-full">
                        <div className="animate-spin rounded-full h-8 w-8 border-t-2 border-b-2 border-blue-500"></div>
                    </div>
                ) : messages.length === 0 ? (
                    <div className="flex justify-center items-center h-full text-gray-500">
                        No messages yet. Start the conversation!
                    </div>
                ) : (
                    <>
                        {hasMore && (
                            <div className="flex justify-center">
                                <button
                                    onClick={loadMoreMessages}
                                    disabled={loading}
                                    className="text-blue-500 text-sm hover:underline"
                                >
                                    {loading ? 'Loading...' : 'Load more messages'}
                                </button>
                            </div>
                        )}

                        {messages.map((message) => (
                            <MessageBubble
                                key={message.id}
                                message={message}
                                isOwnMessage={message.senderId === user?.id}
                            />
                        ))}

                        {typingUsers.length > 0 && (
                            <div className="text-gray-500 text-sm italic">
                                Someone is typing...
                            </div>
                        )}

                        <div ref={messagesEndRef} />
                    </>
                )}
            </div>

            <MessageInput
                onSendMessage={handleSendMessage}
                chatRoomId={chatRoomId}
            />
        </div>
    )
}

export default ChatWindow