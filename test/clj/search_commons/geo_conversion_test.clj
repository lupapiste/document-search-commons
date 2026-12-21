(ns search-commons.geo-conversion-test
  (:require [clojure.test :refer [deftest is]]
            [search-commons.geo-conversion :as sut]))

(deftest numeric-string-coordinates-test
  (is (= [28.34447 62.294884]
         (sut/epsg3067->wgs84 [569734.5 6907755.6333313])
         (sut/epsg3067->wgs84 ["569734.5" "6907755.6333313"])))
  (is (= (sut/wgs84->epsg3067 [28.34447 62.294884])
         (sut/wgs84->epsg3067 ["28.34447" "62.294884"]))))
