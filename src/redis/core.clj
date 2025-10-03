(ns redis.core
  (:gen-class)
  (:require
   [clojure.core :as c]
   [clojure.string :as string]))

(require '[clojure.java.io :as io])
(import '[java.net ServerSocket])

(defn receive-message
  "Read a line of textual data from the given socket"
  [socket]
  (.readLine (io/reader socket)))

(defn send-message
  "Send the given string message out over the given socket"
  [socket msg]
  (let [writer (io/writer socket)]
    (.write writer msg)
    (.flush writer)))

(defn serve [port handler]
  (with-open [server-sock (ServerSocket. port)]
    ;; Since the tester restarts your program quite often, setting SO_REUSEADDR
    ;; ensures that we don't run into 'Address already in use' errors
    (. server-sock (setReuseAddress true))

   (with-open [sock (.accept server-sock)]
    (let [msg-in (receive-message sock)
          msg-out (handler msg-in)]
      (println "Message in: " msg-in)
      (println "Message out: " msg-out)
      (send-message sock msg-out)))))

(comment
  (add-tap println)
  (remove-tap println))

(defn handler
  [& args]
  (let [cmds (as-> args $
               (first $)
               (re-seq #"(.+?)\r\n" $)
               (doto $ (partial map tap>))
               (map #(nth % 1) $))
        res (for [cmd cmds]
                (c/case cmd
                  "PING" "+PONG\r\n"
                  ""))]
    (string/join res)))

(comment
  (handler "*1\r\n$4\r\nPING\r\n")
  (handler "banica\r\nPING\r\n"))

(defn -main
  "I don't do a whole lot ... yet."
  [& args]
  ;; You can use print statements as follows for debugging, they'll be visible when running tests.
  (println "Logs from your program will appear here!")
  ;; Uncomment this block to pass the first stage
  (serve 6379 handler))
