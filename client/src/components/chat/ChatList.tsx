'use client'

import React from 'react'
import Link from 'next/link'
import { ChatRoomDto } from '@/types/chat'
import { formatDistanceToNow } from 'date-fns'

interface ChatListProps {
    chatRooms: ChatRoomDto[]
    activeChatId?: number
    onSelectChat: (chatRoom: ChatRoomDto) => void
}

const ChatList: React.FC<ChatListProps> = ({ chatRooms, activeChatId, onSelectChat }) => {
    return (
        <div className="divide-y divide-gray-200 overflow-y-auto">
            {chatRooms.length === 0 ? (
                <div className="p-4 text-center text-gray-500">
                    <p className="mb-4">No chats yet</p>
                    <Link
                        href="/friends"
                        className="inline-flex items-center px-4 py-2 border border-transparent text-sm font-medium rounded-md shadow-sm text-white bg-blue-600 hover:bg-blue-700"
                    >
                        Start chatting with friends
                    </Link>
                </div>
            ) : (
                chatRooms.map((chatRoom) => (
                    <button
                        key={chatRoom.id}
                        className={`w-full text-left px-4 py-3 hover:bg-gray-50 focus:outline-none ${
                            activeChatId === chatRoom.id ? 'bg-blue-50' : ''
                        }`}
                        onClick={() => onSelectChat(chatRoom)}
                    >
                        <div className="flex justify-between items-start">
                            <div className="flex-1 min-w-0">
                                <p className="text-sm font-medium text-gray-900 truncate">
                                    {chatRoom.name}
                                </p>
                                {chatRoom.lastMessage && (
                                    <p className="text-sm text-gray-500 truncate">
                                        {chatRoom.lastMessage.content}
                                    </p>
                                )}
                            </div>
                            <div className="flex flex-col items-end">
                                {chatRoom.lastMessage?.sentAt && (
                                    <span className="text-xs text-gray-500">
                    {formatDistanceToNow(new Date(chatRoom.lastMessage.sentAt), {
                        addSuffix: false,
                    })}
                  </span>
                                )}
                                {chatRoom.unreadCount && chatRoom.unreadCount > 0 && (
                                    <span className="ml-1 mt-1 bg-blue-600 text-white text-xs rounded-full w-5 h-5 flex items-center justify-center">
                    {chatRoom.unreadCount > 9 ? '9+' : chatRoom.unreadCount}
                  </span>
                                )}
                            </div>
                        </div>
                    </button>
                ))
            )}
        </div>
    )
}

export default ChatList