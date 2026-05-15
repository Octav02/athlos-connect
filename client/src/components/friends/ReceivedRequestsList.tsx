import { FriendConnectionResponse } from '@/types/friends';
import Image from 'next/image';

interface ReceivedRequestsListProps {
    requests: FriendConnectionResponse[];
    onAccept: (connectionId: number) => Promise<void>;
    onReject: (connectionId: number) => Promise<void>;
}

export default function ReceivedRequestsList({ requests, onAccept, onReject }: ReceivedRequestsListProps) {
    const sortedRequests = [...requests].sort(
        (a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
    );

    const formatDate = (dateString: string) => {
        const date = new Date(dateString);
        return new Intl.DateTimeFormat('en-US', {
            month: 'short',
            day: 'numeric',
            year: 'numeric',
        }).format(date);
    };

    return (
        <ul role="list" className="divide-y divide-gray-200">
            {sortedRequests.map((request) => (
                <li key={request.id} className="py-4">
                    <div className="flex items-center space-x-4">
                        <div className="flex-shrink-0">
                            {request.requesterProfilePictureUrl ? (
                                <Image
                                    className="h-10 w-10 rounded-full object-cover"
                                    src={request.requesterProfilePictureUrl}
                                    alt={`${request.requesterFirstName} ${request.requesterLastName}`}
                                    width={40}
                                    height={40}
                                />
                            ) : (
                                <div className="h-10 w-10 rounded-full bg-gray-200 flex items-center justify-center">
                  <span className="text-gray-500 font-medium text-sm">
                    {request.requesterFirstName.charAt(0)}
                      {request.requesterLastName.charAt(0)}
                  </span>
                                </div>
                            )}
                        </div>
                        <div className="min-w-0 flex-1">
                            <p className="text-sm font-medium text-gray-900">
                                {request.requesterFirstName} {request.requesterLastName}
                            </p>
                            <p className="text-sm text-gray-500 truncate">{request.requesterEmail}</p>
                            <p className="text-xs text-gray-400 mt-1">
                                Requested {formatDate(request.createdAt.toString())}
                            </p>
                        </div>
                        <div className="flex space-x-2">
                            <button
                                onClick={() => onAccept(request.id)}
                                className="inline-flex items-center px-3 py-1.5 border border-transparent text-xs font-medium rounded-md shadow-sm text-white bg-blue-600 hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500"
                            >
                                Accept
                            </button>
                            <button
                                onClick={() => onReject(request.id)}
                                className="inline-flex items-center px-3 py-1.5 border border-gray-300 shadow-sm text-xs font-medium rounded-md text-gray-700 bg-white hover:bg-gray-50 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-gray-500"
                            >
                                Decline
                            </button>
                        </div>
                    </div>
                </li>
            ))}
        </ul>
    );
}