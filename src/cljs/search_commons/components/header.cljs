(ns search-commons.components.header
  (:require [clojure.string :as string]
            [reagent.core :as reagent]
            [search-commons.utils.i18n :refer [t]]
            [search-commons.utils.state :as state]))

(defn display-name [user]
  (let [{:keys [firstName lastName]} user]
    (when firstName
      (string/join " " (remove string/blank? [firstName lastName])))))

(defn app-link [lang path]
  (str "/app/" lang "/" path))

(defn- icon [class]
  [:i {:class class :aria-hidden true}])

(defn- language-options [current-lang]
  (for [lang [:fi :sv]]
    ^{:key lang}
    [:button {:type "button"
              :lang (name lang)
              :aria-current (when (= lang current-lang) "true")
              :on-click #(state/set-lang! lang)}
     (str (string/upper-case (name lang)) " - " (t lang))]))

(defn- dropdown [open-menu id label trigger-content heading items]
  (let [open? (= id @open-menu)
        close! #(reset! open-menu nil)
        focus-trigger! (fn [group]
                         (some-> (.querySelector group ".search-topbar__trigger") .focus))]
    [:div.search-topbar__dropdown
     {:id id
      :on-blur (fn [event]
                 (let [group (.-currentTarget event)
                       next-focus (.-relatedTarget event)]
                   (when (and (= id @open-menu) (not (.contains group next-focus)))
                     (close!))))
      :on-key-down (fn [event]
                     (when (and open? (= "Escape" (.-key event)))
                       (.preventDefault event)
                       (.stopPropagation event)
                       (focus-trigger! (.-currentTarget event))
                       (close!)))}
     [:button.search-topbar__trigger
      {:type "button"
       :aria-label label
       :aria-controls (str id "-menu")
       :aria-expanded open?
       :on-click (fn [event]
                   (if open?
                     (close!)
                     (let [group (.-parentElement (.-currentTarget event))]
                       (reset! open-menu id)
                       (when (zero? (.-detail event))
                         (reagent/after-render
                           #(when (= id @open-menu)
                              (some-> (.querySelector group ".search-topbar__menu li > *") .focus)))))))}
      trigger-content
      [icon "lupicon-chevron-small-down"]]
     [:div.search-topbar__menu
      {:id (str id "-menu")
       :hidden (not open?)}
      (when heading
        [:div.search-topbar__menu-heading
         [:div (:title heading)]
         (when-let [subtitle (:subtitle heading)]
           [:div.search-topbar__menu-subtitle subtitle])])
      (into [:ul]
            (map-indexed
              (fn [index [tag attrs & content]]
                (let [activate (:on-click attrs)]
                  ^{:key (or (:href attrs) (:lang attrs) index)}
                  [:li (into [tag (assoc attrs :on-click
                                         (fn [event]
                                           (let [group (.closest (.-currentTarget event) ".search-topbar__dropdown")]
                                             (focus-trigger! group)
                                             (close!)
                                             (when activate (activate event)))))]
                             content)]))
              items))]]))

(defn- app-menu-link [[_ attrs & content]]
  ;; The search apps supply their links as Hiccup. Keep their destinations and use the shared menu styling.
  (into [:a (cond-> attrs
              (= "_blank" (:target attrs)) (assoc :rel "noopener"))]
        (map (fn [child]
               (if (and (vector? child) (empty? (rest child))
                        (string/starts-with? (name (first child)) "i."))
                 (conj child {:aria-hidden true})
                 child)))
        content))

(defn header
  "Render the shared search topbar with a caller-provided logo style and optional app links."
  [logo-style & app-links]
  (reagent/with-let [open-menu (reagent/atom nil)
                     close-outside! (fn [event]
                                      (when-let [id @open-menu]
                                        (when-not (some-> (.getElementById js/document id)
                                                          (.contains (.-target event)))
                                          (reset! open-menu nil))))
                     _ (.addEventListener js/document "pointerdown" close-outside!)]
    (let [user (display-name (:user @state/config))
          current-lang (:current-lang @state/translations)
          lang (if (= :unset current-lang) "fi" (name current-lang))
          language (string/upper-case lang)
          apps-label (t "topbar.apps.title")
          user-label (or user (t "Ei käyttäjää"))]
      [:nav.search-topbar {:aria-label (t "topbar.nav.aria-label")}
       [:div.search-topbar__inner
        [:a.search-topbar__logo {:href (app-link lang "authority#!/applications")
                                 :aria-label (t "navigation.dashboard")
                                 :style (assoc logo-style
                                               :background-size "contain"
                                               :background-repeat "no-repeat"
                                               :background-position "left center")}]
        [:div.search-topbar__controls
         [dropdown open-menu "language-select" (str (t "userinfo.language") ": " language)
          [:span language] nil (language-options current-lang)]
         (when (seq app-links)
           [dropdown open-menu "header-apps-dropdown" apps-label
            [:<>
             [:span.search-topbar__apps-icon {:aria-hidden true}]
             [:span.search-topbar__apps-label apps-label]]
            {:title apps-label :subtitle (t "topbar.apps.subtitle")}
            (map app-menu-link app-links)])
         [dropdown open-menu "header-user-dropdown" user-label
          [:<>
           [:span.search-topbar__avatar [icon "lupicon-user"]]
           [:span#user-name.search-topbar__user-name user-label]]
          {:title user-label}
          [[:a {:href (app-link lang "#!/mypage")}
            [icon "lupicon-user"]
            [:span (t "mypage.title")]]
           [:a {:href (app-link lang "logout")}
            [icon "lupicon-log-out"]
            [:span (t "logout")]]]]]]])
    (finally
      (.removeEventListener js/document "pointerdown" close-outside!))))
