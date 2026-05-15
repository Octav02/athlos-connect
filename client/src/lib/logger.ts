type LogLevel = 'debug' | 'info' | 'warn' | 'error';

class Logger {
    private source: string;

    constructor(source: string) {
        this.source = source;
    }

    debug(message: string, ...args: any[]): void {
        this.log('debug', message, ...args);
    }

    info(message: string, ...args: any[]): void {
        this.log('info', message, ...args);
    }

    warn(message: string, ...args: any[]): void {
        this.log('warn', message, ...args);
    }

    error(message: string, ...args: any[]): void {
        this.log('error', message, ...args);
    }

    private log(level: LogLevel, message: string, ...args: any[]): void {
        const timestamp = new Date().toISOString();
        const formattedMessage = `[${timestamp}] [${level.toUpperCase()}] [${this.source}] ${message}`;

        switch (level) {
            case 'debug':
                console.debug(formattedMessage, ...args);
                break;
            case 'info':
                console.info(formattedMessage, ...args);
                break;
            case 'warn':
                console.warn(formattedMessage, ...args);
                break;
            case 'error':
                console.error(formattedMessage, ...args);
                break;
        }


    }



}

export function createLogger(source: string): Logger {
    return new Logger(source);
}