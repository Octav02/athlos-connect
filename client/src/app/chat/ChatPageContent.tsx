'use client'

import { useAuth } from '@/context/AuthContext'
import { useEffect, useState } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'
import Link from 'next/link'
import { chatApi, friendsApi } from '@/lib/api'
import { ChatRoomDto, CreateGroupChatRequest } from '@/types/chat'
import { createLogger } from '@/lib/logger'
import ChatList from '@/components/chat/ChatList'
import ChatWindow from '@/components/chat/ChatWindow'
import { FriendResponse } from '@/types/friends'

const logger = createLogger('ChatPage')

export default function ChatPageContent() {
    const { user, isLoading } = useAuth()
    const router = useRouter()
    const searchParams = useSearchParams()

    const [chatRooms, setChatRooms] = useState<ChatRoomDto[]>([])
    const [selectedChat, setSelectedChat] = useState<ChatRoomDto | null>(null)
    const [isLoadingChats, setIsLoadingChats] = useState(true)
    const [friends, setFriends] = useState<FriendResponse[]>([])
    const [isCreatingChat, setIsCreatingChat] = useState(false)
    const [error, setError] = useState<string | null>(null)
    const [successMessage, setSuccessMessage] = useState<string | null>(null)
    const [showCreateGroup, setShowCreateGroup] = useState(false)
    const [groupName, setGroupName] = useState('')
    const [selectedFriends, setSelectedFriends] = useState<number[]>([])

    useEffect(() => {
        if (!isLoading && !user) {
            router.push('/')
        }
    }, [isLoading, user, router])

    useEffect(() => {
        if (user) {
            fetchChatRooms()
            fetchFriends()
        }
    }, [user])

    useEffect(() => {
        const chatId = searchParams.get('id')
        if (chatId && chatRooms.length > 0) {
            const chat = chatRooms.find(room => room.id === parseInt(chatId))
            if (chat) {
                setSelectedChat(chat)
            }
        }
    }, [searchParams, chatRooms])

    useEffect(() => {
        if (successMessage) {
            const timer = setTimeout(() => {
                setSuccessMessage(null)
            }, 5000)
            return () => clearTimeout(timer)
        }
    }, [successMessage])

    const fetchChatRooms = async () => {
        setIsLoadingChats(true)
        setError(null)
        try {
            const response = await chatApi.getChatRooms()
            console.log('Fetched chat rooms:', response.data.chatRooms)
            setChatRooms(response.data.chatRooms)

            if (!selectedChat && response.data.chatRooms.length > 0) {
                const firstChat = response.data.chatRooms[0]
                setSelectedChat(firstChat)
            }
        } catch (err) {
            logger.error('Error fetching chat rooms', err)
            setError('Failed to load chats')
        } finally {
            setIsLoadingChats(false)
        }
    }

    const fetchFriends = async () => {
        try {
            const response = await friendsApi.getFriends(user!.id)
            setFriends(response.data)
        } catch (err) {
            logger.error('Error fetching friends', err)
        }
    }

    const handleSelectChat = (chatRoom: ChatRoomDto) => {
        console.log('Selected chat room:', chatRoom)
        setSelectedChat(chatRoom)
        router.push(`/chat?id=${chatRoom.id}`)
    }

    const handleChatLeft = async (leftChatRoomId: number) => {
        logger.info(`Handling chat left for room ${leftChatRoomId}`)

        const leftChat = chatRooms.find(room => room.id === leftChatRoomId)
        const chatName = leftChat?.name || 'chat'

        setChatRooms(prevRooms => prevRooms.filter(room => room.id !== leftChatRoomId))

        if (selectedChat?.id === leftChatRoomId) {
            setSelectedChat(null)
            router.push('/chat')
        }

        setSuccessMessage(`You have left "${chatName}"`)

        setError(null)

        fetchChatRooms().catch(err => {
            logger.warn('Failed to refresh chat rooms after leaving', err)
        })
    }

    const startDirectChat = async (friendId: number) => {
        setIsCreatingChat(true)
        setError(null)
        try {
            const response = await chatApi.createDirectChat(friendId)
            setChatRooms(prevRooms => {
                const exists = prevRooms.some(room => room.id === response.data.id)
                return exists ? prevRooms : [response.data, ...prevRooms]
            })
            setSelectedChat(response.data)
            router.push(`/chat?id=${response.data.id}`)
        } catch (err) {
            logger.error('Error creating direct chat', err)
            setError('Failed to start chat')
        } finally {
            setIsCreatingChat(false)
        }
    }

    const createGroupChat = async () => {
        if (!groupName.trim() || selectedFriends.length === 0) {
            setError('Please provide a group name and select at least one friend')
            return
        }

        setIsCreatingChat(true)
        setError(null)
        try {
            const request: CreateGroupChatRequest = {
                name: groupName.trim(),
                participantIds: selectedFriends
            }

            const response = await chatApi.createGroupChat(request)
            setChatRooms(prevRooms => [response.data, ...prevRooms])
            setSelectedChat(response.data)
            setGroupName('')
            setSelectedFriends([])
            setShowCreateGroup(false)
            setSuccessMessage(`Group "${response.data.name}" created successfully`)
            router.push(`/chat?id=${response.data.id}`)
        } catch (err) {
            logger.error('Error creating group chat', err)
            setError('Failed to create group chat')
        } finally {
            setIsCreatingChat(false)
        }
    }

    const toggleFriendSelection = (friendId: number) => {
        setSelectedFriends(prev =>
            prev.includes(friendId)
                ? prev.filter(id => id !== friendId)
                : [...prev, friendId]
        )
    }

    const refreshChatRooms = async () => {
        logger.info('Refreshing chat rooms')
        await fetchChatRooms()
    }

    const dismissMessage = (type: 'error' | 'success') => {
        if (type === 'error') {
            setError(null)
        } else {
            setSuccessMessage(null)
        }
    }

    if (isLoading) {
        return (
            <div className="min-h-screen flex items-center justify-center">
                <div className="animate-spin rounded-full h-12 w-12 border-t-2 border-b-2 border-blue-500"></div>
            </div>
        )
    }

    return (
        <div className="min-h-screen bg-gray-50">
            {/* Header */}
            <header className="bg-white shadow">
                <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6 lg:px-8 flex justify-between items-center">
                    <h1 className="text-3xl font-bold tracking-tight text-gray-900">Chat</h1>
                    <div className="flex items-center space-x-4">
                        <button
                            onClick={refreshChatRooms}
                            disabled={isLoadingChats}
                            className="inline-flex items-center px-3 py-2 border border-gray-300 shadow-sm text-sm leading-4 font-medium rounded-md text-gray-700 bg-white hover:bg-gray-50 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500 disabled:opacity-50"
                            title="Refresh chat list"
                        >
                            <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4 mr-1" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
                            </svg>
                            {isLoadingChats ? 'Refreshing...' : 'Refresh'}
                        </button>
                        <Link href="/dashboard" className="text-sm text-blue-600 hover:text-blue-800">
                            Back to Dashboard
                        </Link>
                    </div>
                </div>
            </header>

            {/* Main Content */}
            <main>
                <div className="mx-auto max-w-7xl py-6 sm:px-6 lg:px-8">
                    {/* Success Message */}
                    {successMessage && (
                        <div className="mb-4 bg-green-50 border-l-4 border-green-400 p-4">
                            <div className="flex justify-between items-center">
                                <div className="flex">
                                    <div className="flex-shrink-0">
                                        <svg className="h-5 w-5 text-green-400" viewBox="0 0 20 20" fill="currentColor">
                                            <path fillRule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zm3.707-9.293a1 1 0 00-1.414-1.414L9 10.586 7.707 9.293a1 1 0 00-1.414 1.414l2 2a1 1 0 001.414 0l4-4z" clipRule="evenodd" />
                                        </svg>
                                    </div>
                                    <div className="ml-3">
                                        <p className="text-sm text-green-700">{successMessage}</p>
                                    </div>
                                </div>
                                <button
                                    onClick={() => dismissMessage('success')}
                                    className="text-green-400 hover:text-green-600"
                                >
                                    <svg className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
                                    </svg>
                                </button>
                            </div>
                        </div>
                    )}

                    <div className="bg-white shadow sm:rounded-lg overflow-hidden">
                        <div className="flex h-[calc(80vh)]">
                            {/* Chat List Sidebar */}
                            <div className="w-1/3 border-r flex flex-col">
                                <div className="p-4 border-b bg-gray-50 flex justify-between items-center">
                                    <h2 className="text-lg font-medium text-gray-900">Conversations</h2>
                                    <button
                                        onClick={() => setShowCreateGroup(!showCreateGroup)}
                                        className="inline-flex items-center p-2 border border-transparent rounded-full text-blue-600 hover:bg-blue-50 focus:outline-none"
                                        title="Create group chat"
                                    >
                                        <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5" viewBox="0 0 20 20" fill="currentColor">
                                            <path fillRule="evenodd" d="M10 5a1 1 0 011 1v3h3a1 1 0 110 2h-3v3a1 1 0 11-2 0v-3H6a1 1 0 110-2h3V6a1 1 0 011-1z" clipRule="evenodd" />
                                        </svg>
                                    </button>
                                </div>

                                {showCreateGroup && (
                                    <div className="p-4 border-b">
                                        <h3 className="text-sm font-medium text-gray-900 mb-2">Create Group Chat</h3>
                                        <input
                                            type="text"
                                            placeholder="Group name"
                                            value={groupName}
                                            onChange={(e) => setGroupName(e.target.value)}
                                            className="w-full p-2 mb-2 border rounded focus:ring-blue-500 focus:border-blue-500"
                                            maxLength={50}
                                        />
                                        <div className="mb-2">
                                            <h4 className="text-xs font-medium text-gray-700 mb-1">Select Friends</h4>
                                            <div className="max-h-40 overflow-y-auto">
                                                {friends.length === 0 ? (
                                                    <p className="text-xs text-gray-500">No friends to add</p>
                                                ) : (
                                                    friends.map((friend) => (
                                                        <div key={friend.id} className="flex items-center py-1">
                                                            <input
                                                                type="checkbox"
                                                                id={`friend-${friend.id}`}
                                                                checked={selectedFriends.includes(friend.id)}
                                                                onChange={() => toggleFriendSelection(friend.id)}
                                                                className="mr-2"
                                                            />
                                                            <label htmlFor={`friend-${friend.id}`} className="text-sm text-gray-800">
                                                                {friend.firstName} {friend.lastName}
                                                            </label>
                                                        </div>
                                                    ))
                                                )}
                                            </div>
                                        </div>
                                        <div className="flex justify-end space-x-2">
                                            <button
                                                onClick={() => {
                                                    setShowCreateGroup(false)
                                                    setGroupName('')
                                                    setSelectedFriends([])
                                                    setError(null)
                                                }}
                                                className="px-3 py-1 text-sm text-gray-600 hover:text-gray-800"
                                            >
                                                Cancel
                                            </button>
                                            <button
                                                onClick={createGroupChat}
                                                disabled={!groupName.trim() || selectedFriends.length === 0 || isCreatingChat}
                                                className={`px-3 py-1 text-sm rounded-md ${
                                                    !groupName.trim() || selectedFriends.length === 0 || isCreatingChat
                                                        ? 'bg-gray-200 text-gray-500 cursor-not-allowed'
                                                        : 'bg-blue-600 text-white hover:bg-blue-700'
                                                }`}
                                            >
                                                {isCreatingChat ? 'Creating...' : 'Create Group'}
                                            </button>
                                        </div>
                                    </div>
                                )}

                                {error && (
                                    <div className="p-2 bg-red-50 text-red-700 text-sm border-b">
                                        <div className="flex justify-between items-center">
                                            <span>{error}</span>
                                            <button
                                                onClick={() => dismissMessage('error')}
                                                className="text-red-500 hover:text-red-700"
                                            >
                                                ×
                                            </button>
                                        </div>
                                    </div>
                                )}

                                {isLoadingChats ? (
                                    <div className="flex-1 flex justify-center items-center">
                                        <div className="animate-spin rounded-full h-8 w-8 border-t-2 border-b-2 border-blue-500"></div>
                                    </div>
                                ) : (
                                    <>
                                        <ChatList
                                            chatRooms={chatRooms}
                                            activeChatId={selectedChat?.id}
                                            onSelectChat={handleSelectChat}
                                        />

                                    </>
                                )}
                            </div>

                            <div className="w-2/3 flex flex-col">
                                {selectedChat ? (
                                    <ChatWindow
                                        chatRoomId={selectedChat.id!}
                                        chatRoomName={selectedChat.name}
                                        isGroupChat={selectedChat.isGroupChat}
                                        participantIds={selectedChat.participantIds || []}
                                        onChatLeft={handleChatLeft}
                                    />
                                ) : (
                                    <div className="flex-1 flex flex-col items-center justify-center text-gray-500 p-4">
                                        <svg xmlns="http://www.w3.org/2000/svg" className="h-16 w-16 mb-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1} d="M8 12h.01M12 12h.01M16 12h.01M21 12c0 4.418-4.03 8-9 8a9.863 9.863 0 01-4.255-.949L3 20l1.395-3.72C3.512 15.042 3 13.574 3 12c0-4.418 4.03-8 9-8s9 3.582 9 8z" />
                                        </svg>
                                        <p className="text-lg mb-1">No conversation selected</p>
                                        <p className="text-sm">Select a chat or start a new conversation</p>
                                    </div>
                                )}
                            </div>
                        </div>
                    </div>
                </div>
            </main>
        </div>
    )
}