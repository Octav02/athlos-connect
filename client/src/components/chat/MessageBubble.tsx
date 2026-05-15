'use client'

import React, { useEffect } from 'react'
import { ChatMessageDto, MessageType } from '@/types/chat'
import { formatDistanceToNow } from 'date-fns'

interface MessageBubbleProps {
    message: ChatMessageDto
    isOwnMessage: boolean
}

const MessageBubble: React.FC<MessageBubbleProps> = ({ message, isOwnMessage }) => {
    useEffect(() => {
        console.log('MessageBubble received message:', message)
        console.log('senderName:', message.senderName)
    }, [message, message.senderName])

    const formattedTime = message.sentAt
        ? formatDistanceToNow(new Date(message.sentAt), { addSuffix: true })
        : ''

    const renderMessageContent = () => {
        switch (message.messageType) {
            case MessageType.IMAGE:
                return message.attachmentUrl ? (
                    <div className="mt-2">
                        <img
                            src={message.attachmentUrl}
                            alt="Attachment"
                            className="max-w-xs rounded-lg"
                            loading="lazy"
                        />
                        <div className="mt-1">{message.content}</div>
                    </div>
                ) : (
                    <div>{message.content}</div>
                )

            case MessageType.FILE:
                return message.attachmentUrl ? (
                    <div className="mt-2">
                        <a
                            href={message.attachmentUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="text-blue-600 hover:underline flex items-center"
                        >
                            <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 mr-1" viewBox="0 0 20 20" fill="currentColor">
                                <path fillRule="evenodd" d="M8 4a3 3 0 00-3 3v4a5 5 0 0010 0V7a1 1 0 112 0v4a7 7 0 11-14 0V7a5 5 0 0110 0v4a3 3 0 11-6 0V7a1 1 0 012 0v4a1 1 0 102 0V7a3 3 0 00-3-3z" clipRule="evenodd" />
                            </svg>
                            {message.content || 'Download attachment'}
                        </a>
                    </div>
                ) : (
                    <div>{message.content}</div>
                )

            case MessageType.SYSTEM:
                return (
                    <div className="italic text-center text-gray-500 text-sm py-1">
                        {message.content}
                    </div>
                )

            default:
                return <div>{message.content}</div>
        }
    }

    if (message.messageType === MessageType.SYSTEM) {
        return (
            <div className="flex justify-center w-full my-2">
                <div className="bg-gray-100 px-3 py-1 rounded-lg max-w-md">
                    {renderMessageContent()}
                </div>
            </div>
        )
    }

    return (
        <div className={`flex ${isOwnMessage ? 'justify-end' : 'justify-start'} mb-2`}>
            <div
                className={`relative max-w-md px-4 py-2 rounded-lg shadow ${
                    isOwnMessage
                        ? 'bg-blue-600 text-white'
                        : 'bg-gray-100 text-gray-800'
                }`}
            >
                {/* Show sender name for all non-system messages */}
                {message.senderName && (
                    <div className="text-xs font-medium mb-1">
                        {message.senderName}
                    </div>
                )}

                {renderMessageContent()}

                <div className={`text-xs mt-1 ${isOwnMessage ? 'text-blue-200' : 'text-gray-500'}`}>
                    {formattedTime}
                    {isOwnMessage && message.isRead && (
                        <span className="ml-2">✓</span>
                    )}
                </div>
            </div>
        </div>
    )
}

export default MessageBubble